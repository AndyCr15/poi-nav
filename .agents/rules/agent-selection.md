---
trigger: always_on
description: Recommend which Cursor mode and model to use when handing over a prompt
---

# Agent selection

When the user asks for a prompt, or asks which agent to use, state the mode and model in one short line before the prompt.

- Building, editing, or publishing this app: **Agent** mode with **Composer 2.5 Fast**.
- Questions, design, or feasibility with no code changes: **Ask** mode. Stay on the current model.
- A large change whose approach is still undecided: **Plan** mode first, then Agent with Composer 2.5 Fast to implement the agreed plan.
- After Composer 2.5 Fast is stuck on the same problem (provider API quirks, playback bugs): suggest one stronger reasoning model available in the picker, and say why.

Do not recommend a model that is not in Cursor's picker. Do not switch models for routine feature work.
