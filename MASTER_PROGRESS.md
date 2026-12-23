# STUDY-MATE continuation — 2026-12-23
Branch: fix/bounded-office-text-import; parent: 6c4dfedbfd348ce52fa61abd8d299555d14d611e. PR #8.

- Previous CI #28 passed Android build, unit tests and emulator screenshots: https://github.com/kabeesh395-oss/STUDY-MATE/actions/runs/51205489337
- Replaced active Gemini generation with opt-in fixed OpenRouter free model; no key at rest or paid fallback. Settings explains data transfer; disabled AI leaves stored study materials accessible. Legacy model preference cannot change provider.
- Chat provider failures are displayed as status, not AI answers or earned XP, and excluded from AI conversation history. Updated Settings and chat bubble theme contrast.
- Added session opt-in/clear regression tests. New Android build and tests pending CI; real free-provider call unverified without authorized key.
- Next: inspect exact PR head CI, fix failures, review remaining document/quiz flows, verify AI opt-in and actual response on Android; signed release and Play Store review pending.
