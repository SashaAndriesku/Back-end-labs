package org.example.lab_12.service;

import com.openhtmltopdf.outputdevice.helper.BaseRendererBuilder;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import freemarker.template.Configuration;
import freemarker.template.Template;
import freemarker.template.TemplateExceptionHandler;
import org.example.lab_12.config.ReportProperties;
import org.example.lab_12.exception.ReportGenerationException;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringWriter;
import java.util.Locale;
import java.util.Map;

@Service
public class PdfRendererService {

    private final Configuration freemarkerConfig;
    private final ReportProperties properties;

    public PdfRendererService(ReportProperties properties) {
        this.properties = properties;
        this.freemarkerConfig = new Configuration(Configuration.VERSION_2_3_33);
        this.freemarkerConfig.setClassForTemplateLoading(PdfRendererService.class, "/reports");
        this.freemarkerConfig.setDefaultEncoding("UTF-8");
        this.freemarkerConfig.setLocale(Locale.forLanguageTag("uk-UA"));
        this.freemarkerConfig.setTemplateExceptionHandler(TemplateExceptionHandler.RETHROW_HANDLER);
    }

    public byte[] renderPdf(String templateName, Map<String, Object> model) {
        try {
            Template template = freemarkerConfig.getTemplate(templateName);
            StringWriter htmlWriter = new StringWriter();
            template.process(model, htmlWriter);
            String xhtml = htmlWriter.toString();

            try (ByteArrayOutputStream pdfOut = new ByteArrayOutputStream()) {
                PdfRendererBuilder builder = new PdfRendererBuilder();
                builder.useFastMode();
                builder.useFont(
                        () -> openFontStream(properties.regularFontPath()),
                        "DejaVu Sans",
                        400,
                        BaseRendererBuilder.FontStyle.NORMAL,
                        true
                );
                builder.useFont(
                        () -> openFontStream(properties.boldFontPath()),
                        "DejaVu Sans",
                        700,
                        BaseRendererBuilder.FontStyle.NORMAL,
                        true
                );
                builder.withHtmlContent(xhtml, null);
                builder.toStream(pdfOut);
                builder.run();
                return pdfOut.toByteArray();
            }
        } catch (Exception e) {
            throw new ReportGenerationException(
                    "Не вдалося сформувати PDF за шаблоном '" + templateName + "': " + e.getMessage(),
                    e
            );
        }
    }

    private InputStream openFontStream(String classpathLocation) {
        String normalized = classpathLocation.startsWith("/") ? classpathLocation.substring(1) : classpathLocation;
        try {
            return new ClassPathResource(normalized).getInputStream();
        } catch (IOException e) {
            throw new IllegalStateException("Не вдалося відкрити файл шрифту: " + classpathLocation, e);
        }
    }
}