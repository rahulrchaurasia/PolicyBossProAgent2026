# POSP nominee: must be 18 or older

## Goal
In step 6 (Nominee Details), the nominee must be at least 18 years old, for every relation, including Spouse.
This follows the website's note: "Nominee must be greater than 18."

## Rules
| Relation | Dates the calendar allows |
|---|---|
| Self | No name or date asked (unchanged) |
| Spouse | 18 years ago or earlier |
| Mother / Father | 18 years ago or earlier, **and** at least 15 years older than the user |
| Son / Daughter | 18 years ago or earlier, **and** at least 15 years younger than the user |

- Someone who turns 18 today is allowed (same rule as the PAN date of birth).
- If the user's own date of birth is not known, only the 18+ rule applies.
- If the user is younger than 33, no son or daughter can fit both rules. Show a message under the relation
  as soon as it is chosen, and on Next: "Your child must be at least 18 to be your nominee. Choose another relation."

## Behaviour
- The calendar opens at the latest allowed date and later dates can't be tapped.
- "Next" checks the same rule again, so a date kept from an earlier relation can't get through.
- Error text: "The nominee must be at least 18 years old."

## Where
- `feature/pospDocs/util/PospDocValidator.kt`: `nomineeDob`, `nomineeDobConstraint`, `nomineeRelation` (new), `nominee`
- `feature/pospDocs/viewmodel/PospDocsViewModel.kt`: show the relation message when a relation is chosen
- No API, field or layout change. Reuse `DateConstraint` and `MIN_AGE_YEARS`.

## Tests
- Exactly 18 today is accepted, one day younger is refused, for every relation with a date.
- The calendar and the Next check agree on both sides of each limit.
- Parent and child 15-year rules still work; user under 33 with a child gets the relation message.
- Unknown user date of birth: the 18+ rule still applies.
