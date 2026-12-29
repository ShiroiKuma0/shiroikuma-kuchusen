package ac.mdiq.podcini.ui.sk

import androidx.compose.ui.graphics.Color

// Upstream names its colours outright (Color.Green, Color.Gray, …). tools/shiroikuma/apply_look.py
// points those names here, so that each of them answers with a role of the UI page.

val SkGreen: Color get() = SkUi.color(SkRole.STATE_GOOD)
val SkRed: Color get() = SkUi.color(SkRole.WARNING)
val SkYellow: Color get() = SkUi.color(SkRole.ACCENT)
val SkCyan: Color get() = SkUi.color(SkRole.STATE_AGAIN)
val SkGray: Color get() = SkUi.color(SkRole.STATE_IDLE)
val SkLightGray: Color get() = SkUi.color(SkRole.TEXT_NOTE)
val SkDarkGray: Color get() = SkUi.color(SkRole.SELECTED_GROUND)
val SkWhite: Color get() = SkUi.color(SkRole.TEXT_BODY)
val SkBlack: Color get() = SkUi.color(SkRole.GROUND)
