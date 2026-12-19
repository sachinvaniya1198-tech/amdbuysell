# Test plan

## Strategy
Pyramid: unit (core, ViewModels) → instrumented/Compose UI → manual exploratory per release. Rules tested with the Firebase Emulator Suite (planned).

## Automated (current)
`ValidatorsTest`: email, password, Indian phone, title/description/price limits, search tokens, rupee formatting.

## Manual regression checklist (per release)
| # | Area | Scenario | Expected |
|---|---|---|---|
| A1 | Auth | Sign up with invalid email | Inline error, no request sent |
| A2 | Auth | Sign up, then log out/in | Profile created once; feed loads |
| A3 | Auth | Forgot password with valid email | "Reset email sent" |
| A4 | Auth | Google sign-in (if configured) | Lands on Home signed in |
| H1 | Feed | Cold start offline after one online session | Cached ads shown |
| H2 | Feed | Scroll to end | Next page loads, spinner disappears at end |
| H3 | Feed | Tap category chip twice | Filter applies, then clears |
| S1 | Search | Search "iphone" | Only ads containing token |
| S2 | Filter | Locality + price 5000–20000 + price low→high | Correct subset and order |
| P1 | Post | Submit with empty fields | Specific validation message |
| P2 | Post | 9 images selected | Capped at 8 |
| P3 | Post | Post with airplane mode | Error shown, no half-created ad |
| P4 | Post | Edit ad title and photos | Detail reflects changes, tokens updated |
| D1 | Detail | Open own ad | Edit / Mark sold shown, no chat/report |
| D2 | Detail | Logged-out tap Chat | Redirect to login |
| D3 | Detail | Report ad twice | Both accepted, no crash |
| C1 | Chat | Buyer sends message | Seller sees it in real time |
| C2 | Chat | Offer ₹5000 | Offer bubble on both sides |
| C3 | Chat | Chat with own ad | Blocked |
| M1 | My ads | Mark sold, re-activate, delete | Status updates; deleted ad disappears from feed |
| F1 | Favourites | Heart on feed → favourites tab | Present; removal syncs |
| X1 | Security | Try editing another user's ad via emulator | Denied by rules |
| X2 | Security | Read another user's chat | Denied |
| N1 | Non-func | TalkBack walkthrough of main flow | All controls announced |
| N2 | Non-func | Dark mode, 200 % font scale | No clipped text |

## Defect workflow
Bug template → label `bug` + severity (S1 crash/data loss … S4 cosmetic) → fix in PR with regression test where possible.
