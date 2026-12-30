package com.marginalreader.app.ui.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import com.marginalreader.app.R

// The three families marginalrevolution.com uses:
// Roboto Flex for headings, titles, bylines and buttons, Merriweather for posts, Open Sans for the rest.

// Cut from the site's own variable font at the weights its stylesheet uses.
val RobotoFlex = FontFamily(
    Font(R.font.roboto_flex_light, FontWeight.Light),
    Font(R.font.roboto_flex_regular, FontWeight.Normal),
    Font(R.font.roboto_flex_medium, FontWeight.Medium),
    Font(R.font.roboto_flex_semibold, FontWeight.SemiBold),
    Font(R.font.roboto_flex_extrabold, FontWeight.ExtraBold),
)

val OpenSans = FontFamily(
    Font(R.font.open_sans_regular, FontWeight.Normal),
    Font(R.font.open_sans_regular_italic, FontWeight.Normal, FontStyle.Italic),
    Font(R.font.open_sans_semibold, FontWeight.SemiBold),
    Font(R.font.open_sans_bold, FontWeight.Bold),
)

val Merriweather = FontFamily(
    Font(R.font.merriweather_regular, FontWeight.Normal),
    Font(R.font.merriweather_regular_italic, FontWeight.Normal, FontStyle.Italic),
    Font(R.font.merriweather_bold, FontWeight.Bold),
)
