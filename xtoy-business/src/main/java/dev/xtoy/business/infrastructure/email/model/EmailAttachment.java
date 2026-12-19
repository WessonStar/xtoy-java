package dev.xtoy.business.infrastructure.email.model;

import com.google.common.net.MediaType;

import java.io.InputStream;
import java.util.Objects;

/**
 * 邮件附件。网关在发送调用期间读取内容，调用方负责关闭流。
 *
 * @param filename 收件人看到的文件名，不能为空白
 * @param contentType MIME 类型，传 {@code null} 时使用 {@code application/octet-stream}
 * @param content 附件内容流，从当前位置读取至流末尾
 */
public record EmailAttachment(String filename, String contentType, InputStream content) {
    public EmailAttachment {
        if (filename == null || filename.isBlank()) {
            throw new IllegalArgumentException("filename must not be blank");
        }
        contentType = contentType == null ? MediaType.OCTET_STREAM.toString() : contentType;
        Objects.requireNonNull(content, "content");
    }
}
