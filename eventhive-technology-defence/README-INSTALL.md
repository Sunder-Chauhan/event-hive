# Install EventHive Technology Defence Skill

This is a separate companion skill. It does not replace or update:
- `eventhive-student-project`
- `eventhive-core-logic-viva`

## Installation

1. Extract `EventHive-Technology-Defence-Skill.zip`.
2. Copy the folder `eventhive-technology-defence` into:

```text
<eventhive-project>/.agents/skills/
```

Expected layout:

```text
eventhive/
└── .agents/
    └── skills/
        ├── eventhive-student-project/
        ├── eventhive-core-logic-viva/
        └── eventhive-technology-defence/
            ├── SKILL.md
            ├── README-INSTALL.md
            └── references/
```

3. Reload Antigravity or start a new conversation so it can discover the new skill.
4. Ask it to use `eventhive-technology-defence` when preparing technology-choice viva questions.

## First prompt

```text
Use the eventhive-technology-defence skill.
Inspect the actual EventHive source code and dependencies first.
Create a technology decision register for every major choice we actually made.
For each one, explain why we used it, what alternatives exist, why those alternatives may or may not fit this project, the limitations of our choice, and which exact file/class/method proves it.
Then prepare difficult examiner cross-questions. Do not invent features or claim that a sandbox/demo integration is production-ready.
Do not change any code yet.
```

## Important

The reference files are study guides. The actual repository is the source of truth. If the project does not use a listed technology, the skill must say so rather than pretend it does.
