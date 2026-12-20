# Optional AI assistant

Phase 4c. A small, **optional** helper that offers suggestions on text a person chooses to send. It is designed so that
the safest behaviour is the default and every wider choice is explicit.

## What it does, and what it deliberately does not

- **Off by default.** It works only when whoever runs LIFELAB sets `ASSISTANT_ENABLED=true` *and* provides
  `ASSISTANT_API_KEY`. A switch without a key is still off. Everything else in LIFELAB works without it.
- **It never reads anything by itself.** It has no access to articles, the journal, goals, ideas or any other module (an
  ArchUnit rule forbids `assistant..` from depending on any of them). The only text that leaves the application is the
  text a person types or pastes into the Assistant page.
- **Consent for every request.** The request must carry `consent: true`, given by ticking a box that names the provider
  ("I agree to send this text to Anthropic") and says that only that text is sent. The box is cleared after each use, and
  the server refuses (400) a request without it.
- **Nothing is kept.** Neither the text nor the reply is stored or logged. The only thing recorded is a counter per
  person and day (table `assistant_usage`, purged after a week), to enforce the daily limit.
- **Suggestions, not decisions.** Four fixed tasks, chosen from a list: improve writing, develop an idea, reflection
  questions, challenge ideas. The instruction for each task is written on the server. A person supplies *material*, never
  instructions: it is placed between `<material>` tags, a closing tag typed into it is neutralised, and the system
  prompt tells the model to treat it as material only. The reflection task gives no advice and no diagnosis and, if
  the text suggests distress, points gently to someone they trust or a professional.
- **Shown as text.** The reply is plain text, rendered as text (markup in it is displayed, never interpreted).

## API

| Method | Path | |
|---|---|---|
| GET | `/api/v1/assistant/status` | `{available, provider, maxInputChars, dailyLimit, usedToday, tasks}`. Never contains the key |
| POST | `/api/v1/assistant/suggestions` | `{task, text, consent}` returns `{task, reply, usedToday, dailyLimit}` |

Errors (RFC 9457, with `code`): `400` validation or no consent; `503 ASSISTANT_UNAVAILABLE` when it is off; `429` with
`Retry-After` once the daily allowance is used; `502 ASSISTANT_FAILED` when the provider cannot answer. A `502` repeats
nothing of the request or of the provider's error, and it **gives the allowance back**.

## Configuration

| Variable | Default | |
|---|---|---|
| `ASSISTANT_ENABLED` | `false` | Master switch |
| `ASSISTANT_API_KEY` | none | A secret. Environment only, never in the repository |
| `ASSISTANT_PROVIDER_NAME` | `Anthropic` | Shown to people: who receives their text |
| `ASSISTANT_BASE_URL` | `https://api.anthropic.com` | |
| `ASSISTANT_MODEL` | `claude-haiku-5-5` | |
| `ASSISTANT_MAX_INPUT_CHARS` | `4000` | Per request |
| `ASSISTANT_MAX_OUTPUT_TOKENS` | `600` | |
| `ASSISTANT_TIMEOUT` | `30s` | Connect and read |
| `ASSISTANT_DAILY_LIMIT` | `20` | Per person per UTC day. There is also an hourly request rate limit (30) |

The provider sits behind `AssistantClient`, with one implementation for the Anthropic Messages API. Using another
provider means one more implementation of that interface and changing `ASSISTANT_PROVIDER_NAME`.

## Decisions that belong to whoever runs the instance

These were not specified, so the conservative option was taken. They are easy to change:

1. **Provider.** Anthropic was used as the default; the name shown to people comes from configuration.
2. **What may leave.** Only what a person submits, per request. If automatic help inside other modules is ever wanted
   (for example "improve this article" from the editor), it must be a new, separately decided step, because it would
   send content from a module and the ArchUnit rule would have to change.
3. **Provider terms.** Text sent is handled by the provider under its own terms and retention. Check them (and any data
   processing agreement your users need) before enabling the assistant for other people.

## Frontend

`/assistant` (in the menu): a task choice, the text box with a character counter, the consent box, the reply with a Copy
button and the remaining allowance. When it is off, the page says so and offers nothing to send.

## Tests

`AssistantApiTest` (a stand-in provider records exactly what is sent), `AssistantDisabledTest` (off by default),
`AnthropicAssistantClientTest` (request shape, headers, parsing, error handling without leaking text), the ArchUnit
rules, Vitest for the send rules, and `e2e/assistant.spec.ts`. The end-to-end run with the assistant on uses
`e2e/support/assistant-stub.mjs`, a local stand-in for the provider: **no real provider was contacted by any test.**

## Limitations

1. Never exercised against the real Anthropic API in this project (no key was used); the adapter is verified against
   the documented request/response shape with a mock server and a local stub only.
2. English instructions; the model is told to answer in the language of the material.
3. No streaming, no conversation history, no saving of replies.
4. The daily allowance is per person, not per instance: there is no global spending cap beyond what the provider
   account itself enforces.
