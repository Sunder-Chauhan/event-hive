# How to Answer Examiner Cross-Questions

## The six-part answer

1. **Purpose:** What problem are we solving?
2. **Choice:** What did we use?
3. **Reason:** Why does it suit this project?
4. **Alternative:** What else could be used?
5. **Trade-off:** What benefit and limitation does our choice have?
6. **Evidence:** Which file, class, method, API or table proves it?

## Example: Why use JPA instead of JDBC?

“JPA maps Java objects to database tables and provides common operations through repository methods. We chose it for regular EventHive operations such as saving events and finding registrations, because it reduces repeated SQL and mapping code. JDBC is another option and gives more direct SQL control, but we would need to write more database-handling code ourselves. For a complex report, a custom SQL query can still be useful. In our project, I can show the entity and repository used for this operation.”

Use only if the project actually uses JPA.

## Example: Why plain JavaScript instead of React?

“Our pages mainly use forms, event cards, tables and simple interactions. Plain JavaScript is enough for those tasks and is easier for us to understand and maintain within this project. React would be helpful for a more interactive interface with many reusable components and shared state, but it would also add another framework and build setup. We chose the simpler tool because it meets our current requirements.”

Use only if the frontend really is plain JavaScript.

## Example: Why MySQL instead of MongoDB?

“Our data has clear relationships: a user registers for an event, and a registration connects those records. MySQL is a relational database and supports primary keys, foreign keys and constraints for those relationships. MongoDB is useful when data is more document-oriented or changes shape frequently. For our registration records, a relational design is a good fit.”

## Example: What if the examiner says your choice is wrong?

Do not argue that one technology is always better. Say:

“That is a valid alternative. It can be better when those requirements matter. For our current project, we chose this approach because [specific reason]. Its limitation is [honest limitation]. If the requirement changed to [condition], I would consider [alternative].”

## If you do not know

Use an honest answer:

“I understand the basic purpose, but I am not fully sure about that detail. I would check the relevant Spring documentation and verify it in our implementation rather than guess.”

Then show what you do know. Never invent an implementation detail.

## Avoid these weak answers

- “Because ChatGPT suggested it.”
- “Because it is the best technology.”
- “Because everyone uses it.”
- “It is more secure” without explaining the actual control.
- “It is real-time” when the code only refreshes periodically.
- “Payment is verified” when only a client-side success message is checked.
- “OTP email verification” when the app displays a fixed demo code.

## Practice answer length

- First answer: about 20–40 seconds.
- Follow-up: answer only the point asked.
- Practical proof: open the exact file and trace the flow.
