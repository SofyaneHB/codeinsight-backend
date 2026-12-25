package com.codeinsight.util;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MarkdownRendererTest {
    @Test
    void rendersMarkdownHeadingsListsAndEmphasis() {
        String html = MarkdownRenderer.rendre(
                "# Analyse\n\n## Problemes detectes\n\n- **[MOYENNE]** unused import");

        assertTrue(html.contains("<h1>Analyse</h1>"));
        assertTrue(html.contains("<h2>Problemes detectes</h2>"));
        assertTrue(html.contains("<ul>"));
        assertTrue(html.contains("<strong>[MOYENNE]</strong>"));
    }

    @Test
    void escapesRawHtmlInModelOutput() {
        String html = MarkdownRenderer.rendre("# Resultat\n\n<script>alert(1)</script>");

        assertFalse(html.contains("<script>"));
        assertTrue(html.contains("&lt;script&gt;"));
    }
}
