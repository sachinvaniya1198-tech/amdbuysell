# Product Requirements: AmdBuySell

## 1. Vision
A trusted, hyper-local classifieds marketplace for **Ahmedabad**: post an ad in under a minute, find things near you, chat and close the deal.

## 2. Competitive analysis (OLX India and peers)
| Capability | OLX | Facebook Marketplace | Quikr | **AmdBuySell v0.1** |
|---|---|---|---|---|
| Free ads | Yes (limits per category) | Yes | Yes | Yes |
| Categories | Cars, Properties, Mobiles, Jobs, Bikes, Electronics, Commercial vehicles, Furniture, Fashion, Books/Sports, Pets, Services | Broad | Broad | Same 12 as OLX |
| Search + filters | Keyword, location, price, category attributes | Yes | Yes | Keyword, locality, price, sort |
| In-app chat + offers | Yes | Messenger | Chat/Call | Yes (real-time) |
| Favourites | Yes | Saved | Yes | Yes |
| Ratings/reviews | Yes | Seller ratings | Limited | Backend ready |
| Verified profiles | Phone / Google / Facebook | FB identity | Phone | Email + Google (phone later) |
| Promoted ads | Paid | Boost | Paid | Roadmap |
| Report / block | Yes | Yes | Yes | Report now, block backend |
| Category-specific fields (km driven, BHK, salary) | Yes | Some | Yes | Roadmap |

**Differentiators for Ahmedabad:** locality-first browsing (Bopal, Satellite, Maninagar...), safe-meeting tips, zero-cost infrastructure so the app can stay ad-light.

## 3. Personas
- **Seller Riya (28, Bopal):** wants to sell a used sofa fast, hates spam calls → chat-only contact.
- **Buyer Kunal (22, student, Navrangpura):** wants cheap second-hand phone/bike nearby, compares prices.
- **Browser Meena (45):** checks local jobs and services, low tech comfort → simple UI, English first, Gujarati/Hindi on roadmap.

## 4. Functional requirements
| ID | Requirement | Status |
|---|---|---|
| F1 | Register/login (email, Google), reset password | Done |
| F2 | Browse feed with category chips, infinite scroll | Done |
| F3 | Search by keyword; filter by locality, price; sort | Done |
| F4 | Post ad: ≤8 photos, title, description, price, negotiable, condition, category, locality | Done |
| F5 | Edit, mark sold/re-activate, delete own ads | Done |
| F6 | Ad detail with photo gallery, share, report, favourite | Done |
| F7 | Real-time chat per ad, offers | Done |
| F8 | Favourites list | Done |
| F9 | Seller reviews (1–5) | Backend done, UI pending |
| F10 | Push notifications for chat | Receiving done, sending pending (needs server) |
| F11 | Phone OTP login | Pending |
| F12 | Block user | Backend done, UI pending |
| F13 | Category-specific attributes | Pending |
| F14 | Featured/promoted ads | Pending (needs payments) |
| F15 | Gujarati & Hindi localisation | Pending |

## 5. Non-functional requirements
- Cold start < 2.5 s on a mid-range device; feed first paint < 2 s on 4G.
- Works with intermittent data (Firestore offline cache, image compression to ≤1280 px).
- Stay inside free tiers at ≤ ~2k DAU (see ARCHITECTURE §5).
- Accessibility: TalkBack labels, 48dp targets, dark mode.
- Privacy: no phone number exposed; DPDP Act 2023 compliance work listed in ROADMAP (privacy policy, delete-account).

## 6. Success metrics
Ads posted / week, % ads with ≥1 chat in 48 h, D7 retention, report rate < 2 % of ads.

## 7. Risks
Fake/scam ads (mitigate: reports, verified email, safety tips, later phone OTP) · free-tier limits · cold-start liquidity (seed ads via local communities).
