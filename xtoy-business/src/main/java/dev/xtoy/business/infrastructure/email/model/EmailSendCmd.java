package dev.xtoy.business.infrastructure.email.model;

import lombok.Builder;

import java.util.List;
import java.util.Objects;

/**
 * 邮件发送参数。至少指定一位收件人和一种正文。
 * 地址字段每项填写一个邮箱地址，同时提供纯文本和 HTML 时，两者作为同一封邮件的备选正文。
 *
 * @param from 发件地址，传 {@code null} 时使用网关配置的发件地址
 * @param replyTo 回复地址，传 {@code null} 时回复发件地址
 * @param to 收件地址列表
 * @param cc 抄送地址列表
 * @param bcc 密送地址列表
 * @param subject 邮件主题，允许为空字符串
 * @param textBody 纯文本正文，传 {@code null} 时省略
 * @param htmlBody HTML 正文，传 {@code null} 时省略
 * @param attachments 附件列表
 */
public record EmailSendCmd(String from, String replyTo, List<String> to, List<String> cc,
                           List<String> bcc, String subject, String textBody, String htmlBody,
                           List<EmailAttachment> attachments) {
    @Builder
    public EmailSendCmd {
        to = to == null ? List.of() : List.copyOf(to);
        cc = cc == null ? List.of() : List.copyOf(cc);
        bcc = bcc == null ? List.of() : List.copyOf(bcc);
        attachments = attachments == null ? List.of() : List.copyOf(attachments);
        if (to.isEmpty() && cc.isEmpty() && bcc.isEmpty()) {
            throw new IllegalArgumentException("at least one recipient is required");
        }
        Objects.requireNonNull(subject, "subject");
        if (textBody == null && htmlBody == null) {
            throw new IllegalArgumentException("textBody or htmlBody is required");
        }
    }
}
