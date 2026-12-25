package com.mediconnect.document.service;

import com.mediconnect.document.storage.PrivateStorage;
import org.apache.pdfbox.Loader;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.io.ByteArrayInputStream;
import java.util.Locale;
import static org.springframework.http.HttpStatus.*;

record CheckedFile(String name, String mime, byte[] data) {
    static CheckedFile validate(MultipartFile file) {
        if (file.isEmpty()) throw new ResponseStatusException(BAD_REQUEST);
        if (file.getSize() > PrivateStorage.LIMIT) throw new ResponseStatusException(PAYLOAD_TOO_LARGE);
        String original = file.getOriginalFilename();
        if (original == null) throw new ResponseStatusException(BAD_REQUEST);
        String name = original.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1).replaceAll("[^a-zA-Z0-9._ -]", "_").strip();
        int dot = name.lastIndexOf('.');
        if (dot <= 0 || name.length() > 255) throw new ResponseStatusException(BAD_REQUEST);
        String mime = switch (name.substring(dot + 1).toLowerCase(Locale.ROOT)) {
            case "pdf" -> "application/pdf";
            case "png" -> "image/png";
            case "jpg", "jpeg" -> "image/jpeg";
            default -> throw new ResponseStatusException(UNSUPPORTED_MEDIA_TYPE);
        };
        if (!mime.equalsIgnoreCase(file.getContentType())) throw new ResponseStatusException(UNSUPPORTED_MEDIA_TYPE);
        try {
            byte[] data = file.getBytes();
            if (mime.equals("application/pdf")) {
                try (var pdf = Loader.loadPDF(data)) {
                    if (pdf.isEncrypted() || pdf.getNumberOfPages() < 1) throw new IllegalArgumentException();
                }
            } else {
                try (var input = new MemoryCacheImageInputStream(new ByteArrayInputStream(data))) {
                    var reader = ImageIO.getImageReaders(input).next();
                    try {
                        reader.setInput(input);
                        if (!mime.equalsIgnoreCase("image/" + reader.getFormatName())
                                || (long) reader.getWidth(0) * reader.getHeight(0) > 16000000) {
                            throw new IllegalArgumentException();
                        }
                        reader.read(0);
                    } finally {
                        reader.dispose();
                    }
                }
            }
            return new CheckedFile(name, mime, data);
        } catch (Exception invalid) {
            throw new ResponseStatusException(UNSUPPORTED_MEDIA_TYPE);
        }
    }
}
