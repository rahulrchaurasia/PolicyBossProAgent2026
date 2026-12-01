# Iconography & Directional Chevron Guidelines

## Strict Rule: No Literal `<` or `>` Characters in UI Text
1. **Never use literal `<` or `>` characters inside UI labels, buttons, links, headers, or cards** as directional arrows or chevrons (e.g., never write `"Policy Details >"`, `"View All >"`, `"< Back"`).
2. **Always Use Project Chevron Drawables**:
   - Right / Forward / Action chevrons: `painterResource(id = R.drawable.ic_chevron_right)` (or `TextWithChevron` from `com.policyboss.policybosspro.ui.components.text.TextWithChevron`).
   - Left / Back / Previous chevrons: `painterResource(id = R.drawable.ic_chevron_left)` (or `AppBackButton` from `com.policyboss.policybosspro.ui.components.button.AppBackButton`).
3. **Always Set Explicit `tint` on `Icon`**:
   - `R.drawable.ic_chevron_right` has a white default stroke (`#ffffff`), and `R.drawable.ic_chevron_left` has a dark slate stroke (`#344054`).
   - Always render them via Compose `Icon(...)` with an explicit `tint` matching the adjacent label/content color (e.g., `tint = AppColors.Slate700`, `AppColors.TextPrimary`, or `Color.White`) and appropriate `Modifier.size(14.dp..20.dp)`.
4. **Exceptions**:
   - Standard code comparisons (`count > 0`), log formatting, HTML/XML tags, and instructional prose breadcrumbs (such as `"Sync Corner > My Contacts"`) are unaffected.
