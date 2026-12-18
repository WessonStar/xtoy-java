package dev.xtoy.common.io.content;

import java.io.Closeable;
import java.io.IOException;
import java.nio.channels.Channels;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

/**
 * 打开本地文件，并从同一个文件句柄获取内容长度。
 */
public final class XFileContentSource implements XContentSource<Path> {
    @Override
    public XOpenedContent open(Path path) throws IOException {
        return openFile(path, Files.probeContentType(path), null);
    }

    static XOpenedContent openFile(Path path, String contentType, Closeable cleanup) throws IOException {
        FileChannel file = FileChannel.open(path, StandardOpenOption.READ);
        try {
            return new XOpenedContent(Channels.newInputStream(file), file.size(), contentType, cleanup);
        } catch (IOException | RuntimeException | Error failure) {
            try (file) {
                throw failure;
            }
        }
    }
}
