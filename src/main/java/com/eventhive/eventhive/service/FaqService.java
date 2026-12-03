package com.eventhive.eventhive.service;

import com.eventhive.eventhive.entity.Faq;
import com.eventhive.eventhive.repository.FaqRepository;
import org.json.JSONArray;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;

@Service
public class FaqService {

    private static final Set<String> STOP_WORDS = Set.of(
            "how", "what", "when", "where", "which", "who", "why", "does", "did",
            "can", "could", "would", "should", "the", "for", "and", "with", "from",
            "into", "is", "are", "was", "my", "your", "you", "do", "to", "in",
            "of", "on", "a", "an", "me", "tell", "about", "please", "find",
            "get", "work", "works", "eventhive", "event", "events", "campus"
    );

    private final FaqRepository faqRepository;
    private final HttpClient httpClient;

    @Value("${gemini.api.key:}")
    private String geminiApiKey;

    public FaqService(FaqRepository faqRepository) {
        this.faqRepository = faqRepository;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(8))
                .build();
    }

    public boolean isAiFallbackConfigured() {
        return geminiApiKey != null && !geminiApiKey.trim().isEmpty();
    }

    public List<Faq> getAllFaqs() {
        return faqRepository.findAllByOrderByIdAsc();
    }

    public Faq createFaq(Faq faq) {
        if (faq.getQuestion() == null || faq.getQuestion().trim().isEmpty()) {
            throw new IllegalArgumentException("FAQ question is required.");
        }
        if (faq.getAnswer() == null || faq.getAnswer().trim().isEmpty()) {
            throw new IllegalArgumentException("FAQ answer is required.");
        }
        faq.setId(null);
        faq.setQuestion(faq.getQuestion().trim());
        faq.setAnswer(faq.getAnswer().trim());
        faq.setKeywords(faq.getKeywords() != null ? faq.getKeywords().trim() : "");
        faq.setCategory(faq.getCategory() != null && !faq.getCategory().trim().isEmpty()
                ? faq.getCategory().trim()
                : "General");
        return faqRepository.save(faq);
    }

    public void deleteFaq(Long id) {
        if (!faqRepository.existsById(id)) {
            throw new IllegalArgumentException("FAQ not found.");
        }
        faqRepository.deleteById(id);
    }

    // Answer from stored MySQL FAQs first; call optional Google AI Studio only if configured
    public Map<String, Object> answerQuestion(String rawQuestion) {
        if (rawQuestion == null || rawQuestion.trim().isEmpty()) {
            throw new IllegalArgumentException("Please enter a question.");
        }

        String trimmedQuery = rawQuestion.trim();
        List<Faq> allFaqs = faqRepository.findAllByOrderByIdAsc();

        Faq bestMatch = null;
        int bestScore = 0;
        Set<String> queryTokens = extractTokens(trimmedQuery);

        for (Faq faq : allFaqs) {
            if (faq.getQuestion() != null && faq.getQuestion().trim().equalsIgnoreCase(trimmedQuery)) {
                bestMatch = faq;
                bestScore = 100;
                break;
            }

            int score = scoreFaq(faq, queryTokens);
            if (score > bestScore) {
                bestScore = score;
                bestMatch = faq;
            }
        }

        if (bestMatch != null && bestScore >= 3) {
            Map<String, Object> result = new HashMap<>();
            result.put("answeredFrom", "FAQ_DATABASE");
            result.put("modeLabel", "Stored FAQ Knowledge Base");
            result.put("matchedQuestion", bestMatch.getQuestion());
            result.put("category", bestMatch.getCategory());
            result.put("answer", bestMatch.getAnswer());
            result.put("suggestions", List.of());
            return result;
        }

        // Only try external AI if user explicitly set gemini.api.key on backend
        if (isAiFallbackConfigured() && !allFaqs.isEmpty()) {
            Optional<String> aiReply = askGoogleAiStudio(trimmedQuery, allFaqs);
            if (aiReply.isPresent()) {
                Map<String, Object> aiResult = new HashMap<>();
                aiResult.put("answeredFrom", "GOOGLE_AI_STUDIO");
                aiResult.put("modeLabel", "AI-Assisted Help (Google AI Studio)");
                aiResult.put("matchedQuestion", null);
                aiResult.put("category", "AI Fallback");
                aiResult.put("answer", aiReply.get());
                aiResult.put("suggestions", getSuggestionQuestions(allFaqs));
                return aiResult;
            }
        }

        // Truthful fallback: never invent event dates, fees, or policies
        Map<String, Object> noMatch = new HashMap<>();
        noMatch.put("answeredFrom", "NO_MATCH");
        noMatch.put("modeLabel", "Stored FAQ Knowledge Base");
        noMatch.put("matchedQuestion", null);
        noMatch.put("category", "Not Found");
        noMatch.put(
                "answer",
                "I could not find an answer to that question in EventHive's stored FAQ database. "
                        + "Try asking about OTP verification, event registration, test payments, QR tickets, check-in, cancellation, notifications, or organizer approvals."
        );
        noMatch.put("suggestions", getSuggestionQuestions(allFaqs));
        return noMatch;
    }

    // Seed starter EventHive FAQs once if the table is empty
    public void seedDefaultFaqsIfEmpty() {
        if (faqRepository.count() > 0) {
            return;
        }

        List<Faq> defaults = List.of(
                new Faq(
                        "How do I verify my EventHive account or OTP?",
                        "After signing up as a Student or Club Organizer, EventHive generates a 6-digit OTP valid for 10 minutes (with up to 5 attempts). If test SMTP mail is configured, it is sent by email; otherwise, use the code displayed in Simulated Local OTP Mode on verify-otp.html.",
                        "otp, verify, verification, code, email, signup, login, resend",
                        "Accounts & OTP"
                ),
                new Faq(
                        "How do I register for a campus event?",
                        "Log in with a verified Student account, open Events, select an approved open event, and click Register for Event (for free events) or Proceed to Test Payment (for paid events). Seats and registration deadlines are checked automatically by Java.",
                        "register, registration, join, apply, seat, seats, deadline, book",
                        "Registrations"
                ),
                new Faq(
                        "How do paid event payments work in EventHive?",
                        "Paid events use Razorpay Test Mode when test keys (rzp_test_...) are configured, or a clearly labelled Simulated Local Test Payment panel when unset. Your registration stays PENDING_PAYMENT until the Java backend verifies the payment signature.",
                        "pay, paid, payment, razorpay, fee, fees, rupee, money, test, checkout",
                        "Payments"
                ),
                new Faq(
                        "Where can I find or download my QR ticket?",
                        "Once your registration status is CONFIRMED, open Student Dashboard (My Registrations) or the Event Details page and click View QR to display or download your PNG QR ticket.",
                        "qr, ticket, pass, download, png, barcode, entry",
                        "QR Tickets"
                ),
                new Faq(
                        "How does event gate QR check-in work?",
                        "At the event entrance, an Admin opens the Admin Dashboard QR Ticket Check-In section, scans the student's QR code using the camera/image scanner or enters the EH-... ticket code manually, and marks the ticket CHECKED_IN once.",
                        "scan, scanner, checkin, check, entrance, gate, admin, attendance",
                        "Check-In"
                ),
                new Faq(
                        "Can I cancel my registration and what happens to my seat?",
                        "Students can cancel CONFIRMED or PENDING_PAYMENT registrations from Student Dashboard or Event Details before the event starts, unless their ticket has already been checked in. Freeing a seat makes it available again; test payments are not automatically refunded.",
                        "cancel, cancellation, refund, withdraw, leave, delete",
                        "Registrations"
                ),
                new Faq(
                        "How do Club Organizers create and publish events?",
                        "Log in as a Club Organizer, fill in the Create New Event form on the Organizer Dashboard, and submit. New or edited organizer events wait in PENDING status until an Admin approves them.",
                        "organizer, club, create, submit, pending, approve, approval, reject, manage, host",
                        "Organizers"
                ),
                new Faq(
                        "How do notifications work in EventHive?",
                        "EventHive stores in-app alerts in MySQL for registrations, test payment confirmations, QR check-ins, and event approvals. Dashboards refresh alerts automatically every 30 seconds (no external SMS or email push).",
                        "notification, notifications, alert, alerts, unread, bell, sms, push",
                        "Notifications"
                )
        );
        faqRepository.saveAll(defaults);
    }

    private int scoreFaq(Faq faq, Set<String> queryTokens) {
        if (queryTokens.isEmpty()) {
            return 0;
        }
        Set<String> keywordTokens = extractTokens(faq.getKeywords());
        Set<String> questionTokens = extractTokens(faq.getQuestion());
        Set<String> categoryTokens = extractTokens(faq.getCategory());

        int score = 0;
        for (String token : queryTokens) {
            if (keywordTokens.contains(token)) {
                score += 4;
            } else if (questionTokens.contains(token)) {
                score += 2;
            } else if (categoryTokens.contains(token)) {
                score += 1;
            }
        }
        return score;
    }

    private Set<String> extractTokens(String text) {
        Set<String> tokens = new HashSet<>();
        if (text == null || text.trim().isEmpty()) {
            return tokens;
        }
        String cleaned = text.toLowerCase().replaceAll("[^a-z0-9\\s]", " ");
        for (String part : cleaned.split("\\s+")) {
            if (part.length() >= 2 && !STOP_WORDS.contains(part)) {
                tokens.add(part);
            }
        }
        return tokens;
    }

    private List<String> getSuggestionQuestions(List<Faq> allFaqs) {
        List<String> suggestions = new ArrayList<>();
        for (int i = 0; i < Math.min(3, allFaqs.size()); i++) {
            suggestions.add(allFaqs.get(i).getQuestion());
        }
        return suggestions;
    }

    private Optional<String> askGoogleAiStudio(String question, List<Faq> faqs) {
        try {
            StringBuilder kb = new StringBuilder();
            for (Faq faq : faqs) {
                kb.append("- Q: ").append(faq.getQuestion())
                        .append("\n  A: ").append(faq.getAnswer()).append("\n");
            }

            String prompt = "You are the EventHive college portal assistant. Answer the user question using ONLY the FAQ facts below. "
                    + "Do not invent event dates, fees, seat availability, or college rules. "
                    + "If the question is unrelated or cannot be answered from these FAQs, say it is not available in EventHive FAQs.\n\n"
                    + "Stored FAQs:\n" + kb
                    + "\nUser question: " + question;

            JSONObject part = new JSONObject().put("text", prompt);
            JSONObject content = new JSONObject().put("parts", new JSONArray().put(part));
            JSONObject body = new JSONObject().put("contents", new JSONArray().put(content));

            String url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key="
                    + geminiApiKey.trim();

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(12))
                    .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                return Optional.empty();
            }

            JSONObject json = new JSONObject(response.body());
            JSONArray candidates = json.optJSONArray("candidates");
            if (candidates == null || candidates.isEmpty()) {
                return Optional.empty();
            }
            JSONObject firstCandidate = candidates.getJSONObject(0);
            JSONObject candidateContent = firstCandidate.optJSONObject("content");
            if (candidateContent == null) {
                return Optional.empty();
            }
            JSONArray parts = candidateContent.optJSONArray("parts");
            if (parts == null || parts.isEmpty()) {
                return Optional.empty();
            }
            String text = parts.getJSONObject(0).optString("text", "").trim();
            return text.isEmpty() ? Optional.empty() : Optional.of(text);
        } catch (Exception e) {
            return Optional.empty();
        }
    }
}
