package com.codeinsight.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.lowagie.text.Document;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfWriter;
import jakarta.ejb.Stateless;
import com.codeinsight.model.Analyse;
import com.codeinsight.model.ProblemeDetecte;
import java.io.ByteArrayOutputStream;
import java.io.OutputStream;

@Stateless
public class RapportService {

    public void genererPdf(Analyse a, OutputStream out) throws Exception {
        Document doc = new Document();
        PdfWriter.getInstance(doc, out);
        doc.open();
        doc.add(new Paragraph("Rapport d'analyse - " + a.getProjet().getNom()));
        doc.add(new Paragraph("Score global : " + a.getScoreGlobal() + " / 100"));
        for (ProblemeDetecte p : a.getProblemes()) {
            doc.add(new Paragraph("[" + p.getGravite() + "] " + p.getFichier() + ":" + p.getLigne() + " " + p.getMessage()));
        }
        doc.add(new Paragraph("Synthese IA : " + a.getSyntheseIA()));
        doc.close();
    }

    public byte[] genererQrCode(String url) throws Exception {
        BitMatrix m = new QRCodeWriter().encode(url, BarcodeFormat.QR_CODE, 250, 250);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        MatrixToImageWriter.writeToStream(m, "PNG", baos);
        return baos.toByteArray();
    }
}
