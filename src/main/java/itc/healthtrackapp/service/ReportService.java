package itc.healthtrackapp.service;

import itc.healthtrackapp.model.HealthMetric;
import itc.healthtrackapp.model.UserProfile;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.font.PDType1Font;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class ReportService {
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.systemDefault());
    private static final DateTimeFormatter FILE_FORMAT =
            DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss").withZone(ZoneId.systemDefault());

    public Path exportPdf(UserProfile profile, List<HealthMetric> metrics) throws IOException {
        Path reports = Path.of("build", "healthtrack-reports");
        Files.createDirectories(reports);
        Path file = reports.resolve("reporte-" + safe(profile.getNombre()) + "-" + FILE_FORMAT.format(java.time.Instant.now()) + ".pdf");

        try {
            exportPdfWithPdfBox(profile, metrics, file);
        } catch (LinkageError error) {
            exportSimplePdf(profile, metrics, file);
        }
        return file;
    }

    private void exportPdfWithPdfBox(UserProfile profile, List<HealthMetric> metrics, Path file) throws IOException {
        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage();
            document.addPage(page);
            PDType1Font regular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            PDType1Font bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
            try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
                float y = 750;
                for (String row : reportLines(profile, metrics)) {
                    PDType1Font font = row.startsWith("HealthTrack") || row.equals("Resumen clinico")
                            || row.equals("Historial reciente") || row.equals("Recomendacion principal")
                            ? bold : regular;
                    y = line(stream, font, row.startsWith("HealthTrack") ? 16 : 10, 50, y, row);
                    if (y < 60) {
                        break;
                    }
                }
            }
            document.save(file.toFile());
        }
    }

    public Path exportCsv(UserProfile profile, List<HealthMetric> metrics) throws IOException {
        Path reports = Path.of("build", "healthtrack-reports");
        Files.createDirectories(reports);
        Path file = reports.resolve("historial-" + safe(profile.getNombre()) + "-" + FILE_FORMAT.format(java.time.Instant.now()) + ".csv");
        StringBuilder csv = new StringBuilder("fecha,presionSistolica,presionDiastolica,glucosa,peso,imc,frecuenciaCardiaca,nivelAlerta,recomendacion\n");
        for (HealthMetric metric : metrics) {
            csv.append(formatDate(metric)).append(',')
                    .append(val(metric.getPresionSistolica())).append(',')
                    .append(val(metric.getPresionDiastolica())).append(',')
                    .append(val(metric.getGlucosa())).append(',')
                    .append(val(metric.getPeso())).append(',')
                    .append(val(metric.getImc())).append(',')
                    .append(val(metric.getFrecuenciaCardiaca())).append(',')
                    .append(metric.getNivelAlerta() == null ? "" : metric.getNivelAlerta().value()).append(',')
                    .append('"').append(metric.getRecomendacion() == null ? "" : metric.getRecomendacion().replace("\"", "'")).append('"')
                    .append('\n');
        }
        Files.writeString(file, csv);
        return file;
    }

    public Path exportExcel(UserProfile profile, List<HealthMetric> metrics) throws IOException {
        Path reports = Path.of("build", "healthtrack-reports");
        Files.createDirectories(reports);
        Path file = reports.resolve("historial-" + safe(profile.getNombre()) + "-" + FILE_FORMAT.format(java.time.Instant.now()) + ".xlsx");

        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(file))) {
            entry(zip, "[Content_Types].xml", """
                    <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                    <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
                      <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
                      <Default Extension="xml" ContentType="application/xml"/>
                      <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
                      <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
                    </Types>
                    """);
            entry(zip, "_rels/.rels", """
                    <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                    <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                      <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
                    </Relationships>
                    """);
            entry(zip, "xl/_rels/workbook.xml.rels", """
                    <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                    <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                      <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
                    </Relationships>
                    """);
            entry(zip, "xl/workbook.xml", """
                    <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                    <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"
                              xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
                      <sheets>
                        <sheet name="Historial" sheetId="1" r:id="rId1"/>
                      </sheets>
                    </workbook>
                    """);
            entry(zip, "xl/worksheets/sheet1.xml", worksheetXml(metrics));
        }
        return file;
    }

    private static float line(PDPageContentStream stream, PDType1Font font, int size, float x, float y, String text)
            throws IOException {
        stream.beginText();
        stream.setFont(font, size);
        stream.newLineAtOffset(x, y);
        stream.showText(strip(text));
        stream.endText();
        return y - (size + 6);
    }

    private static List<String> wrap(String text, int maxChars) {
        if (text == null || text.isBlank()) {
            return List.of("");
        }
        List<String> lines = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (String word : text.split("\\s+")) {
            if (current.length() + word.length() + 1 > maxChars && !current.isEmpty()) {
                lines.add(current.toString());
                current.setLength(0);
            }
            if (!current.isEmpty()) {
                current.append(' ');
            }
            current.append(word);
        }
        if (!current.isEmpty()) {
            lines.add(current.toString());
        }
        return lines;
    }

    private static void exportSimplePdf(UserProfile profile, List<HealthMetric> metrics, Path file) throws IOException {
        List<String> lines = reportLines(profile, metrics);
        StringBuilder content = new StringBuilder("BT\n/F1 11 Tf\n14 TL\n50 760 Td\n");
        for (String line : lines) {
            content.append('(').append(pdfEscape(strip(line))).append(") Tj\nT*\n");
        }
        content.append("ET\n");

        byte[] contentBytes = content.toString().getBytes(StandardCharsets.US_ASCII);
        List<byte[]> objects = List.of(
                "<< /Type /Catalog /Pages 2 0 R >>\n".getBytes(StandardCharsets.US_ASCII),
                "<< /Type /Pages /Kids [3 0 R] /Count 1 >>\n".getBytes(StandardCharsets.US_ASCII),
                "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] /Resources << /Font << /F1 4 0 R >> >> /Contents 5 0 R >>\n".getBytes(StandardCharsets.US_ASCII),
                "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\n".getBytes(StandardCharsets.US_ASCII),
                ("<< /Length " + contentBytes.length + " >>\nstream\n" + content + "endstream\n").getBytes(StandardCharsets.US_ASCII)
        );

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write("%PDF-1.4\n".getBytes(StandardCharsets.US_ASCII));
        List<Integer> offsets = new ArrayList<>();
        for (int i = 0; i < objects.size(); i++) {
            offsets.add(out.size());
            out.write(((i + 1) + " 0 obj\n").getBytes(StandardCharsets.US_ASCII));
            out.write(objects.get(i));
            out.write("endobj\n".getBytes(StandardCharsets.US_ASCII));
        }
        int xref = out.size();
        out.write(("xref\n0 " + (objects.size() + 1) + "\n").getBytes(StandardCharsets.US_ASCII));
        out.write("0000000000 65535 f \n".getBytes(StandardCharsets.US_ASCII));
        for (int offset : offsets) {
            out.write(String.format("%010d 00000 n \n", offset).getBytes(StandardCharsets.US_ASCII));
        }
        out.write(("trailer\n<< /Size " + (objects.size() + 1) + " /Root 1 0 R >>\nstartxref\n" + xref + "\n%%EOF\n")
                .getBytes(StandardCharsets.US_ASCII));
        Files.write(file, out.toByteArray());
    }

    private static List<String> reportLines(UserProfile profile, List<HealthMetric> metrics) {
        List<String> lines = new ArrayList<>();
        lines.add("HealthTrack Community - Reporte de salud");
        lines.add("");
        lines.add("Paciente: " + value(profile.getNombre()));
        lines.add("Condicion: " + value(profile.getCondicion()));
        lines.add("Ciudad: " + value(profile.getCiudad()));
        lines.add("");
        lines.add("Resumen clinico");
        lines.add("Registros analizados: " + metrics.size());
        lines.add("Promedio de presion: " + avgPressure(metrics));
        lines.add("Promedio de glucosa: " + avg(metrics.stream().filter(m -> m.getGlucosa() != null).map(m -> m.getGlucosa().doubleValue()).toList()));
        lines.add("Promedio de IMC: " + avg(metrics.stream().filter(m -> m.getImc() != null).map(HealthMetric::getImc).toList()));
        lines.add("Alertas detectadas: " + metrics.stream().filter(m -> !"normal".equals(m.getNivelAlerta().value())).count());
        lines.add("");
        lines.add("Historial reciente");
        for (HealthMetric metric : metrics.stream().limit(14).toList()) {
            lines.add(formatDate(metric) + " | PA " + val(metric.getPresionSistolica()) + "/" + val(metric.getPresionDiastolica())
                    + " | Glucosa " + val(metric.getGlucosa())
                    + " | Peso " + val(metric.getPeso())
                    + " | IMC " + val(metric.getImc())
                    + " | " + (metric.getNivelAlerta() == null ? "Sin alerta" : metric.getNivelAlerta().label()));
        }
        lines.add("");
        lines.add("Recomendacion principal");
        String recommendation = metrics.isEmpty() ? "Sin registros suficientes." : metrics.get(0).getRecomendacion();
        lines.addAll(wrap(recommendation == null ? "" : recommendation, 88));
        return lines;
    }

    private static String worksheetXml(List<HealthMetric> metrics) {
        StringBuilder xml = new StringBuilder("""
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
                  <sheetData>
                """);
        int row = 1;
        xml.append(row(row++, List.of("Fecha", "Sistolica", "Diastolica", "Glucosa", "Peso", "IMC", "Frecuencia cardiaca", "Nivel alerta", "Recomendacion")));
        for (HealthMetric metric : metrics) {
            xml.append(row(row++, List.of(
                    formatDate(metric),
                    val(metric.getPresionSistolica()),
                    val(metric.getPresionDiastolica()),
                    val(metric.getGlucosa()),
                    val(metric.getPeso()),
                    val(metric.getImc()),
                    val(metric.getFrecuenciaCardiaca()),
                    metric.getNivelAlerta() == null ? "" : metric.getNivelAlerta().label(),
                    metric.getRecomendacion() == null ? "" : metric.getRecomendacion()
            )));
        }
        xml.append("""
                  </sheetData>
                </worksheet>
                """);
        return xml.toString();
    }

    private static String row(int rowNumber, List<String> values) {
        StringBuilder row = new StringBuilder("    <row r=\"").append(rowNumber).append("\">");
        for (int i = 0; i < values.size(); i++) {
            row.append("<c r=\"").append(column(i)).append(rowNumber).append("\" t=\"inlineStr\"><is><t>")
                    .append(xml(values.get(i))).append("</t></is></c>");
        }
        return row.append("</row>\n").toString();
    }

    private static String column(int index) {
        StringBuilder result = new StringBuilder();
        int value = index;
        do {
            result.insert(0, (char) ('A' + (value % 26)));
            value = value / 26 - 1;
        } while (value >= 0);
        return result.toString();
    }

    private static void entry(ZipOutputStream zip, String name, String content) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(content.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    private static String avgPressure(List<HealthMetric> metrics) {
        double sys = metrics.stream().filter(m -> m.getPresionSistolica() != null)
                .mapToInt(HealthMetric::getPresionSistolica).average().orElse(Double.NaN);
        double dia = metrics.stream().filter(m -> m.getPresionDiastolica() != null)
                .mapToInt(HealthMetric::getPresionDiastolica).average().orElse(Double.NaN);
        return Double.isNaN(sys) || Double.isNaN(dia) ? "-" : String.format(Locale.US, "%.0f/%.0f", sys, dia);
    }

    private static String avg(List<Double> values) {
        double value = values.stream().mapToDouble(Double::doubleValue).average().orElse(Double.NaN);
        return Double.isNaN(value) ? "-" : String.format(Locale.US, "%.1f", value);
    }

    private static String xml(String text) {
        return text == null ? "" : text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static String pdfEscape(String text) {
        return text.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)");
    }

    private static String formatDate(HealthMetric metric) {
        return metric == null || metric.getFecha() == null ? "" : DATE_FORMAT.format(metric.getFecha());
    }

    private static String val(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private static String value(String value) {
        return value == null ? "" : value;
    }

    private static String safe(String value) {
        return value == null || value.isBlank() ? "paciente" : value.replaceAll("[^A-Za-z0-9]", "-").toLowerCase();
    }

    private static String strip(String text) {
        return text == null ? "" : text.replaceAll("[^\\x20-\\x7E]", "");
    }
}
