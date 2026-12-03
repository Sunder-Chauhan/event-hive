# EventHive Core Logic & Viva Skill — Installation

This is a **new, separate companion skill**. It does not replace or overwrite the previously installed `eventhive-student-project` skill.

## Install alongside the first skill

Extract this ZIP. Copy the folder `eventhive-core-logic-viva` into:

```text
<eventhive-repository>/.agents/skills/eventhive-core-logic-viva/
```

The resulting layout should look like:

```text
<eventhive-repository>/
└── .agents/
    └── skills/
        ├── eventhive-student-project/       # existing first skill — leave unchanged
        └── eventhive-core-logic-viva/       # this new skill
            ├── SKILL.md
            ├── README-INSTALL.md
            └── references/
                ├── FEATURE_LOGIC_WALKTHROUGHS.md
                ├── VIVA_QUESTION_BANK.md
                ├── EXPLAIN_A_CLASS_OR_METHOD.md
                ├── TEST_AND_DEMO_CHECKLIST.md
                ├── INTEGRATION_TRUTH_LABELS.md
                └── STUDENT_LEARNING_WORKFLOW.md
```

If the first skill folder has a different name, do not rename it. Just add this new folder next to it.

## First prompt for Antigravity

```text
Use the eventhive-core-logic-viva skill together with the existing eventhive-student-project skill. Do not overwrite or modify either skill folder.

Inspect the current EventHive repository. For each existing module, tell me its actual purpose, request flow, important Java class/method, database table and current implementation status. Do not invent missing classes or claim planned/simulated integrations are live.

Start with the signup/login module. Explain its logic in beginner-friendly language and point to the real files. Do not change code yet. After the explanation, give Nandi 3 short viva questions to check her understanding.
```
