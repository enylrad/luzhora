package es.enylrad.luzhora.core.designsystem

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import es.enylrad.luzhora.core.designsystem.theme.LuzhoraTheme

/** Underlined text that opens [url] in the browser. */
@Composable
fun ExternalLink(
    text: String,
    url: String,
    modifier: Modifier = Modifier,
) {
    val linkStyle = SpanStyle(
        color = MaterialTheme.colorScheme.primary,
        textDecoration = TextDecoration.Underline,
    )
    Text(
        text = buildAnnotatedString {
            withLink(LinkAnnotation.Url(url, TextLinkStyles(style = linkStyle))) { append(text) }
        },
        style = MaterialTheme.typography.bodySmall,
        modifier = modifier.padding(vertical = LinkVerticalPadding),
    )
}

@PreviewLightDark
@Composable
private fun ExternalLinkPreview() {
    LuzhoraTheme(dynamicColor = false) {
        Surface {
            ExternalLink(text = "Example (example.com)", url = "https://example.com")
        }
    }
}

private val LinkVerticalPadding = 4.dp
