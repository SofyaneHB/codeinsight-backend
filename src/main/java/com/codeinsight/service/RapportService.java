package com.codeinsight.service;

import com.codeinsight.model.Analyse;
import com.codeinsight.model.ProblemeDetecte;
import com.codeinsight.model.Projet;
import com.codeinsight.model.enums.Gravite;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.lowagie.text.Chunk;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.ColumnText;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfPageEventHelper;
import com.lowagie.text.pdf.PdfWriter;
import jakarta.ejb.Stateless;
import org.commonmark.node.BlockQuote;
import org.commonmark.node.BulletList;
import org.commonmark.node.Code;
import org.commonmark.node.Emphasis;
import org.commonmark.node.FencedCodeBlock;
import org.commonmark.node.HardLineBreak;
import org.commonmark.node.Heading;
import org.commonmark.node.HtmlBlock;
import org.commonmark.node.HtmlInline;
import org.commonmark.node.Image;
import org.commonmark.node.IndentedCodeBlock;
import org.commonmark.node.Link;
import org.commonmark.node.ListItem;
import org.commonmark.node.Node;
import org.commonmark.node.OrderedList;
import org.commonmark.node.SoftLineBreak;
import org.commonmark.node.StrongEmphasis;
import org.commonmark.node.Text;
import org.commonmark.node.ThematicBreak;
import org.commonmark.parser.Parser;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Stateless
public class RapportService {
    private static final BaseFont HELVETICA = createFont();
    private static final BaseFont HELVETICA_BOLD = createBoldFont();
    private static final Color NAVY = new Color(25, 39, 67);
    private static final Color TEAL = new Color(35, 150, 139);
    private static final Color TEXT = new Color(44, 55, 69);
    private static final Color MUTED = new Color(105, 117, 132);
    private static final Color PALE = new Color(246, 248, 251);
    private static final Color BORDER = new Color(221, 226, 233);

    private static final Font EYEBROW_FONT = new Font(HELVETICA_BOLD, 8, Font.BOLD, new Color(191, 224, 224));
    private static final Font TITLE_FONT = new Font(HELVETICA_BOLD, 22, Font.BOLD, Color.WHITE);
    private static final Font PROJECT_FONT = new Font(HELVETICA, 13, Font.NORMAL, Color.WHITE);
    private static final Font SECTION_FONT = new Font(HELVETICA_BOLD, 12, Font.BOLD, NAVY);
    private static final Font LABEL_FONT = new Font(HELVETICA_BOLD, 7.5f, Font.BOLD, MUTED);
    private static final Font BODY_FONT = new Font(HELVETICA, 9.5f, Font.NORMAL, TEXT);
    private static final Font SMALL_FONT = new Font(HELVETICA, 8, Font.NORMAL, MUTED);
    private static final Font HEADER_FONT = new Font(HELVETICA_BOLD, 8, Font.BOLD, Color.WHITE);
    private static final Font FOOTER_FONT = new Font(HELVETICA, 7.5f, Font.NORMAL, MUTED);
    private static final Font INLINE_CODE_FONT = new Font(Font.COURIER, 8.5f, Font.NORMAL, NAVY);
    private static final Font CODE_BLOCK_FONT = new Font(Font.COURIER, 8, Font.NORMAL, NAVY);
    private static final Parser MARKDOWN_PARSER = Parser.builder().build();
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("d MMMM yyyy, HH:mm", Locale.FRENCH);

    public void genererPdf(Analyse analyse, OutputStream out) throws Exception {
        Document document = new Document(PageSize.A4, 42, 42, 42, 52);
        PdfWriter writer = PdfWriter.getInstance(document, out);
        writer.setPageEvent(new ReportPageEvent());
        document.open();

        try {
            Projet projet = analyse.getProjet();
            String projectName = projet == null ? "Projet non renseigné" : display(projet.getNom());
            List<ProblemeDetecte> findings = analyse.getProblemes() == null
                    ? List.of()
                    : analyse.getProblemes().stream().filter(problem -> problem != null).toList();

            addBanner(document, projectName);
            addMetadata(document, analyse, projet);
            addScoreSummary(document, analyse, findings);
            addSectionTitle(document, "Synthèse IA");
            addSynthesis(document, analyse.getSyntheseIA());
            addSectionTitle(document, "Problèmes détectés (" + findings.size() + ")");
            addFindings(document, findings);
        } finally {
            document.close();
        }
    }

    public byte[] genererQrCode(String url) throws Exception {
        BitMatrix matrix = new QRCodeWriter().encode(url, BarcodeFormat.QR_CODE, 250, 250);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        MatrixToImageWriter.writeToStream(matrix, "PNG", output);
        return output.toByteArray();
    }

    private static void addBanner(Document document, String projectName) throws DocumentException {
        PdfPTable banner = new PdfPTable(1);
        banner.setWidthPercentage(100);

        PdfPCell cell = new PdfPCell();
        cell.setBackgroundColor(NAVY);
        cell.setBorder(Rectangle.NO_BORDER);
        cell.setPadding(18);
        cell.addElement(new Paragraph("CODEINSIGHT  /  RAPPORT D'ANALYSE", EYEBROW_FONT));
        Paragraph title = new Paragraph("Analyse du projet", TITLE_FONT);
        title.setSpacingBefore(7);
        title.setSpacingAfter(4);
        cell.addElement(title);
        cell.addElement(new Paragraph(projectName, PROJECT_FONT));
        banner.addCell(cell);
        document.add(banner);
    }

    private static void addMetadata(Document document, Analyse analyse, Projet projet)
            throws DocumentException {
        PdfPTable metadata = new PdfPTable(3);
        metadata.setWidthPercentage(100);
        metadata.setWidths(new float[]{1.2f, 1, 1});
        metadata.setSpacingAfter(14);

        LocalDateTime date = analyse.getDateAnalyse();
        addMetadataCell(metadata, "DATE D'ANALYSE",
                date == null ? "Non renseignée" : DATE_FORMAT.format(date));
        addMetadataCell(metadata, "LANGAGE", projet == null ? "Non renseigné" : display(projet.getLangage()));
        addMetadataCell(metadata, "STATUT", statusLabel(analyse));
        document.add(metadata);
    }

    private static void addMetadataCell(PdfPTable table, String label, String value) {
        PdfPCell cell = new PdfPCell();
        cell.setBorder(Rectangle.BOTTOM);
        cell.setBorderColor(BORDER);
        cell.setBorderWidthBottom(0.8f);
        cell.setPaddingTop(8);
        cell.setPaddingBottom(10);
        cell.setPaddingLeft(4);
        cell.setPaddingRight(4);
        cell.addElement(new Paragraph(label, LABEL_FONT));
        Paragraph valueParagraph = new Paragraph(value, BODY_FONT);
        valueParagraph.setSpacingBefore(4);
        cell.addElement(valueParagraph);
        table.addCell(cell);
    }

    private static void addScoreSummary(Document document, Analyse analyse, List<ProblemeDetecte> findings)
            throws DocumentException {
        PdfPTable summary = new PdfPTable(2);
        summary.setWidthPercentage(100);
        summary.setWidths(new float[]{34, 66});
        summary.setSpacingAfter(4);

        PdfPCell scoreCell = new PdfPCell();
        scoreCell.setBackgroundColor(new Color(238, 246, 247));
        scoreCell.setBorder(Rectangle.NO_BORDER);
        scoreCell.setPadding(14);
        scoreCell.addElement(new Paragraph("SCORE GLOBAL", LABEL_FONT));

        Double score = analyse.getScoreGlobal();
        String scoreText = score == null || !Double.isFinite(score)
                ? "N/E"
                : java.text.NumberFormat.getNumberInstance(Locale.FRENCH).format(score);
        Font scoreFont = new Font(HELVETICA_BOLD, 28, Font.BOLD, scoreColor(score));
        Paragraph scoreValue = new Paragraph(scoreText, scoreFont);
        scoreValue.setSpacingBefore(3);
        scoreValue.setSpacingAfter(1);
        scoreCell.addElement(scoreValue);
        scoreCell.addElement(new Paragraph(score == null ? "Non évalué sur 100" : "sur 100", SMALL_FONT));
        summary.addCell(scoreCell);

        PdfPCell findingsCell = new PdfPCell();
        findingsCell.setBackgroundColor(PALE);
        findingsCell.setBorder(Rectangle.NO_BORDER);
        findingsCell.setPadding(14);
        findingsCell.addElement(new Paragraph("PROBLÈMES DÉTECTÉS", LABEL_FONT));
        Paragraph total = new Paragraph(Integer.toString(findings.size()),
                new Font(HELVETICA_BOLD, 18, Font.BOLD, NAVY));
        total.setSpacingBefore(2);
        total.setSpacingAfter(7);
        findingsCell.addElement(total);
        findingsCell.addElement(severityCounts(findings));
        summary.addCell(findingsCell);

        document.add(summary);
    }

    private static PdfPTable severityCounts(List<ProblemeDetecte> findings) throws DocumentException {
        Map<Gravite, Integer> counts = new EnumMap<>(Gravite.class);
        for (Gravite gravite : Gravite.values()) counts.put(gravite, 0);
        for (ProblemeDetecte finding : findings) {
            if (finding.getGravite() != null) {
                counts.compute(finding.getGravite(), (key, value) -> value + 1);
            }
        }

        PdfPTable countsTable = new PdfPTable(4);
        countsTable.setWidthPercentage(100);
        for (Gravite gravite : Gravite.values()) {
            PdfPCell cell = new PdfPCell();
            cell.setBackgroundColor(severityTint(gravite));
            cell.setBorder(Rectangle.NO_BORDER);
            cell.setPadding(6);
            cell.addElement(new Paragraph(severityLabel(gravite).toUpperCase(Locale.FRENCH), severityLabelFont(gravite)));
            Paragraph count = new Paragraph(Integer.toString(counts.get(gravite)),
                    new Font(HELVETICA_BOLD, 12, Font.BOLD, severityColor(gravite)));
            count.setSpacingBefore(3);
            cell.addElement(count);
            countsTable.addCell(cell);
        }
        return countsTable;
    }

    private static void addSynthesis(Document document, String synthesis) throws DocumentException {
        PdfPTable panel = new PdfPTable(1);
        panel.setWidthPercentage(100);
        String content = synthesis == null || synthesis.isBlank()
                ? "Aucune synthèse n'est disponible pour cette analyse."
                : synthesis.trim();
        Node markdown = MARKDOWN_PARSER.parse(content);
        for (Node block = markdown.getFirstChild(); block != null; block = block.getNext()) {
            addMarkdownBlock(panel, block, 0);
        }
        document.add(panel);
    }

    private static void addMarkdownBlock(PdfPTable panel, Node node, int depth) {
        if (node instanceof Heading heading) {
            int size = switch (heading.getLevel()) {
                case 1 -> 16;
                case 2 -> 13;
                default -> 11;
            };
            Phrase content = inlineContent(heading, new Font(HELVETICA_BOLD, size, Font.BOLD, NAVY));
            addMarkdownCell(panel, new Paragraph(content), depth, PALE);
        } else if (node instanceof org.commonmark.node.Paragraph paragraph) {
            Paragraph content = new Paragraph(inlineContent(paragraph, BODY_FONT));
            content.setLeading(14);
            addMarkdownCell(panel, content, depth, PALE);
        } else if (node instanceof BulletList bulletList) {
            addMarkdownList(panel, bulletList, depth, false, 1);
        } else if (node instanceof OrderedList orderedList) {
            addMarkdownList(panel, orderedList, depth, true, orderedList.getStartNumber());
        } else if (node instanceof FencedCodeBlock codeBlock) {
            addCodeBlock(panel, codeBlock.getLiteral(), depth);
        } else if (node instanceof IndentedCodeBlock codeBlock) {
            addCodeBlock(panel, codeBlock.getLiteral(), depth);
        } else if (node instanceof BlockQuote quote) {
            for (Node child = quote.getFirstChild(); child != null; child = child.getNext()) {
                addMarkdownBlock(panel, child, depth + 1);
            }
        } else if (node instanceof ThematicBreak) {
            PdfPCell separator = new PdfPCell();
            separator.setBorder(Rectangle.BOTTOM);
            separator.setBorderColor(BORDER);
            separator.setBorderWidthBottom(0.8f);
            separator.setPaddingTop(5);
            panel.addCell(separator);
        } else if (node instanceof HtmlBlock htmlBlock) {
            addMarkdownCell(panel, new Paragraph(htmlBlock.getLiteral(), BODY_FONT), depth, PALE);
        } else {
            for (Node child = node.getFirstChild(); child != null; child = child.getNext()) {
                addMarkdownBlock(panel, child, depth);
            }
        }
    }

    private static void addMarkdownList(PdfPTable panel, Node list, int depth, boolean ordered, int start) {
        int index = start;
        for (Node item = list.getFirstChild(); item != null; item = item.getNext()) {
            if (!(item instanceof ListItem)) continue;
            boolean markerAdded = false;
            for (Node child = item.getFirstChild(); child != null; child = child.getNext()) {
                if (child instanceof org.commonmark.node.Paragraph paragraph) {
                    Paragraph content = new Paragraph();
                    content.setLeading(14);
                    content.add(new Chunk(ordered ? index + ". " : "• ",
                            new Font(HELVETICA_BOLD, 9, Font.BOLD, TEAL)));
                    content.add(inlineContent(paragraph, BODY_FONT));
                    addMarkdownCell(panel, content, depth, PALE);
                    markerAdded = true;
                } else {
                    addMarkdownBlock(panel, child, depth + 1);
                }
            }
            if (ordered) index++;
            if (!markerAdded) addMarkdownCell(panel, new Paragraph("•", BODY_FONT), depth, PALE);
        }
    }

    private static Phrase inlineContent(Node parent, Font font) {
        Phrase content = new Phrase();
        for (Node child = parent.getFirstChild(); child != null; child = child.getNext()) {
            appendInline(content, child, font);
        }
        return content;
    }

    private static void appendInline(Phrase content, Node node, Font font) {
        if (node instanceof Text text) {
            content.add(new Chunk(text.getLiteral(), font));
        } else if (node instanceof Code code) {
            Chunk inlineCode = new Chunk(code.getLiteral(), INLINE_CODE_FONT);
            inlineCode.setBackground(new Color(230, 235, 242), 2, 1, 2, 1);
            content.add(inlineCode);
        } else if (node instanceof StrongEmphasis) {
            appendChildren(content, node, styledFont(font, Font.BOLD));
        } else if (node instanceof Emphasis) {
            appendChildren(content, node, styledFont(font, Font.ITALIC));
        } else if (node instanceof Link) {
            appendChildren(content, node, styledFont(font, Font.UNDERLINE, TEAL));
        } else if (node instanceof Image image) {
            appendChildren(content, image, font);
        } else if (node instanceof HardLineBreak) {
            content.add(Chunk.NEWLINE);
        } else if (node instanceof SoftLineBreak) {
            content.add(new Chunk(" ", font));
        } else if (node instanceof HtmlInline htmlInline) {
            content.add(new Chunk(htmlInline.getLiteral(), font));
        } else {
            appendChildren(content, node, font);
        }
    }

    private static void appendChildren(Phrase content, Node parent, Font font) {
        for (Node child = parent.getFirstChild(); child != null; child = child.getNext()) {
            appendInline(content, child, font);
        }
    }

    private static Font styledFont(Font font, int style) {
        return styledFont(font, style, font.getColor());
    }

    private static Font styledFont(Font font, int style, Color color) {
        Font styled = new Font(font);
        styled.setStyle(font.getStyle() | style);
        styled.setColor(color);
        return styled;
    }

    private static void addCodeBlock(PdfPTable panel, String code, int depth) {
        Paragraph content = new Paragraph();
        content.setLeading(11);
        String[] lines = code.split("\\R", -1);
        for (int index = 0; index < lines.length; index++) {
            content.add(new Chunk(lines[index], CODE_BLOCK_FONT));
            if (index < lines.length - 1) content.add(Chunk.NEWLINE);
        }
        addMarkdownCell(panel, content, depth, new Color(237, 241, 246));
    }

    private static void addMarkdownCell(PdfPTable panel, Element content, int depth, Color background) {
        PdfPCell cell = new PdfPCell();
        cell.setBackgroundColor(background);
        cell.setBorder(Rectangle.NO_BORDER);
        cell.setPaddingTop(4);
        cell.setPaddingBottom(4);
        cell.setPaddingLeft(10 + depth * 12);
        cell.setPaddingRight(10);
        cell.addElement(content);
        panel.addCell(cell);
    }

    private static void addFindings(Document document, List<ProblemeDetecte> findings)
            throws DocumentException {
        if (findings.isEmpty()) {
            PdfPCell empty = new PdfPCell(new Phrase(
                    "Aucun problème n'a été détecté lors de cette analyse.", BODY_FONT));
            empty.setBackgroundColor(new Color(240, 253, 244));
            empty.setBorder(Rectangle.NO_BORDER);
            empty.setPadding(12);
            PdfPTable message = new PdfPTable(1);
            message.setWidthPercentage(100);
            message.addCell(empty);
            document.add(message);
            return;
        }

        PdfPTable table = new PdfPTable(4);
        table.setWidthPercentage(100);
        table.setWidths(new float[]{15, 31, 16, 38});
        table.setHeaderRows(1);
        table.setSplitRows(true);
        addTableHeader(table, "GRAVITÉ");
        addTableHeader(table, "EMPLACEMENT");
        addTableHeader(table, "CATÉGORIE");
        addTableHeader(table, "DESCRIPTION");

        int row = 0;
        for (ProblemeDetecte finding : findings) {
            boolean alternate = row++ % 2 == 1;
            Gravite severity = finding.getGravite();
            PdfPCell severityCell = dataCell(alternate ? PALE : Color.WHITE);
            severityCell.setBackgroundColor(severityTint(severity));
            severityCell.setPhrase(new Phrase(severityLabel(severity), severityLabelFont(severity)));
            severityCell.setHorizontalAlignment(Element.ALIGN_CENTER);
            table.addCell(severityCell);

            String location = display(finding.getFichier());
            if (finding.getLigne() != null) location += ":" + finding.getLigne();
            table.addCell(textCell(location, SMALL_FONT, alternate ? PALE : Color.WHITE));
            table.addCell(textCell(display(finding.getCategorie()), BODY_FONT,
                    alternate ? PALE : Color.WHITE));
            table.addCell(descriptionCell(finding, alternate));
        }
        document.add(table);
    }

    private static void addTableHeader(PdfPTable table, String title) {
        PdfPCell cell = new PdfPCell(new Phrase(title, HEADER_FONT));
        cell.setBackgroundColor(NAVY);
        cell.setBorder(Rectangle.NO_BORDER);
        cell.setPadding(7);
        table.addCell(cell);
    }

    private static PdfPCell dataCell(Color background) {
        PdfPCell cell = new PdfPCell();
        cell.setBackgroundColor(background);
        cell.setBorder(Rectangle.BOTTOM);
        cell.setBorderColor(BORDER);
        cell.setBorderWidthBottom(0.5f);
        cell.setPadding(7);
        cell.setVerticalAlignment(Element.ALIGN_TOP);
        return cell;
    }

    private static PdfPCell textCell(String text, Font font, Color background) {
        PdfPCell cell = dataCell(background);
        cell.setPhrase(new Phrase(text, font));
        return cell;
    }

    private static PdfPCell descriptionCell(ProblemeDetecte finding, boolean alternate) {
        PdfPCell cell = dataCell(alternate ? PALE : Color.WHITE);
        Paragraph description = new Paragraph(display(finding.getMessage()), BODY_FONT);
        description.setLeading(13);
        String explanation = finding.getExplicationIA();
        if (explanation != null && !explanation.isBlank()) {
            description.add(Chunk.NEWLINE);
            description.add(new Chunk("Analyse IA : ", new Font(HELVETICA_BOLD, 8, Font.BOLD, MUTED)));
            description.add(new Chunk(explanation.trim(), SMALL_FONT));
        }
        cell.addElement(description);
        return cell;
    }

    private static void addSectionTitle(Document document, String title) throws DocumentException {
        PdfPTable heading = new PdfPTable(1);
        heading.setWidthPercentage(100);
        heading.setSpacingBefore(15);
        heading.setSpacingAfter(7);
        PdfPCell cell = new PdfPCell(new Phrase(title, SECTION_FONT));
        cell.setBorder(Rectangle.BOTTOM);
        cell.setBorderColor(TEAL);
        cell.setBorderWidthBottom(1.2f);
        cell.setPaddingLeft(0);
        cell.setPaddingRight(0);
        cell.setPaddingTop(0);
        cell.setPaddingBottom(5);
        heading.addCell(cell);
        document.add(heading);
    }

    private static String statusLabel(Analyse analyse) {
        return analyse.getStatut() == null
                ? "Non renseigné"
                : titleCase(analyse.getStatut().name().replace('_', ' ').toLowerCase(Locale.FRENCH));
    }

    private static String titleCase(String value) {
        if (value.isEmpty()) return value;
        return value.substring(0, 1).toUpperCase(Locale.FRENCH) + value.substring(1);
    }

    private static String display(String value) {
        return value == null || value.isBlank() ? "—" : value.trim();
    }

    private static String severityLabel(Gravite gravite) {
        if (gravite == null) return "Inconnue";
        return switch (gravite) {
            case CRITIQUE -> "Critique";
            case HAUTE -> "Haute";
            case MOYENNE -> "Moyenne";
            case FAIBLE -> "Faible";
        };
    }

    private static Font severityLabelFont(Gravite gravite) {
        return new Font(HELVETICA_BOLD, 8, Font.BOLD, severityColor(gravite));
    }

    private static Color scoreColor(Double score) {
        if (score == null || !Double.isFinite(score)) return MUTED;
        if (score >= 80) return new Color(21, 128, 61);
        if (score >= 50) return new Color(180, 83, 9);
        return new Color(185, 28, 28);
    }

    private static Color severityColor(Gravite gravite) {
        if (gravite == null) return MUTED;
        return switch (gravite) {
            case CRITIQUE -> new Color(153, 27, 27);
            case HAUTE -> new Color(194, 65, 12);
            case MOYENNE -> new Color(161, 98, 7);
            case FAIBLE -> new Color(21, 128, 61);
        };
    }

    private static Color severityTint(Gravite gravite) {
        if (gravite == null) return PALE;
        return switch (gravite) {
            case CRITIQUE -> new Color(254, 242, 242);
            case HAUTE -> new Color(255, 247, 237);
            case MOYENNE -> new Color(254, 252, 232);
            case FAIBLE -> new Color(240, 253, 244);
        };
    }

    private static BaseFont createFont() {
        try {
            return BaseFont.createFont(BaseFont.HELVETICA, BaseFont.CP1252, BaseFont.NOT_EMBEDDED);
        } catch (DocumentException | java.io.IOException exception) {
            throw new ExceptionInInitializerError(exception);
        }
    }

    private static BaseFont createBoldFont() {
        try {
            return BaseFont.createFont(BaseFont.HELVETICA_BOLD, BaseFont.CP1252, BaseFont.NOT_EMBEDDED);
        } catch (DocumentException | java.io.IOException exception) {
            throw new ExceptionInInitializerError(exception);
        }
    }

    private static final class ReportPageEvent extends PdfPageEventHelper {
        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            com.lowagie.text.pdf.PdfContentByte canvas = writer.getDirectContent();
            float lineY = document.bottomMargin() - 8;
            canvas.saveState();
            canvas.setColorStroke(BORDER);
            canvas.setLineWidth(0.6f);
            canvas.moveTo(document.left(), lineY);
            canvas.lineTo(document.right(), lineY);
            canvas.stroke();
            ColumnText.showTextAligned(canvas, Element.ALIGN_LEFT,
                    new Phrase("CODEINSIGHT | RAPPORT D'ANALYSE", FOOTER_FONT),
                    document.left(), lineY - 14, 0);
            ColumnText.showTextAligned(canvas, Element.ALIGN_RIGHT,
                    new Phrase("Page " + writer.getPageNumber(), FOOTER_FONT),
                    document.right(), lineY - 14, 0);
            canvas.restoreState();
        }
    }
}
