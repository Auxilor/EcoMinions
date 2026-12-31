package wiki.ecohub.ecominions.core.text

import wiki.ecohub.config.Config
import wiki.ecohub.ecominions.core.placeholders.TemplateContext
import wiki.ecohub.ecominions.core.placeholders.TemplateRenderer

/**
 * Reads admin-authored text out of the language file and renders it.
 *
 * The only route from a lang path to a finished string; edges never format text
 * themselves.
 */
class Messages(
    private val lang: Config,
    private val renderer: TemplateRenderer
) {
    fun line(path: String, context: TemplateContext = TemplateContext.EMPTY): String =
        renderer.render(lang.getString(path), context)

    fun lines(path: String, context: TemplateContext = TemplateContext.EMPTY): List<String> =
        renderer.render(lang.getStrings(path), context)

    /** Renders text that came from somewhere other than the language file, e.g. a menu title. */
    fun render(text: String, context: TemplateContext = TemplateContext.EMPTY): String =
        renderer.render(text, context)

    /** @return Whether the language file defines [path], so optional buttons and lines can be left out. */
    fun has(path: String): Boolean = lang.has(path)

    /** Unrendered text, for callers that need the raw template. */
    fun raw(path: String): String = lang.getString(path)

    /**
     * Renders [path] and drops each line whose template uses [placeholder] when that
     * placeholder rendered to nothing, so an empty optional value leaves no blank line.
     */
    fun linesWithout(path: String, placeholder: String, context: TemplateContext): List<String> {
        val templates = lang.getStrings(path)
        return renderer.render(templates, context).filterIndexed { index, line ->
            line.isNotBlank() || templates.getOrNull(index)?.contains("%$placeholder%") != true
        }
    }
}
