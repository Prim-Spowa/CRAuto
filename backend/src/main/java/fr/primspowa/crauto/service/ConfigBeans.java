package fr.primspowa.crauto.service;

import fr.primspowa.crauto.git.GitHistoryReader;
import fr.primspowa.crauto.pdf.PdfExporter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.nio.file.Path;
import java.time.ZoneId;

@Configuration
public class ConfigBeans {

    @Bean
    GitHistoryReader gitHistoryReader(@Value("${crauto.repos-root}") String root) {
        return new GitHistoryReader(Path.of(root));
    }

    @Bean
    PdfExporter pdfExporter() {
        return new PdfExporter();
    }

    @Bean
    ZoneId reportZone(@Value("${crauto.zone}") String zone) {
        return ZoneId.of(zone);
    }
}
