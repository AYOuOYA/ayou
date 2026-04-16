package com.business.emailbusiness.utils;

import com.business.emailbusiness.model.InboxEmail;
import lombok.extern.slf4j.Slf4j;
import javax.mail.*;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;
import javax.mail.internet.MimeUtility;
import java.io.*;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.UUID;

@Slf4j
public class EmailParseUtil {

    public static InboxEmail parseMimeMessage(MimeMessage msg, String toEmail, String baseSavePath) throws Exception {
        InboxEmail entity = new InboxEmail();

        // 1. 提取 Message-ID (去掉尖括号)
        String rawMsgId = msg.getMessageID();
        if (rawMsgId != null) {
            entity.setMessageId(rawMsgId.replace("<", "").replace(">", ""));
        }

        // ⭐ 核心新增：提取 In-Reply-To 字段，用于追溯回复关系
        String[] inReplyToHeader = msg.getHeader("In-Reply-To");
        if (inReplyToHeader != null && inReplyToHeader.length > 0) {
            String parentId = inReplyToHeader[0].replace("<", "").replace(">", "").trim();
            entity.setInReplyTo(parentId);
            log.info("检测到回复邮件，父级ID: {}", parentId);
        }

        // 2. 解码主题
        String rawSubject = msg.getSubject();
        entity.setSubject(rawSubject != null ? MimeUtility.decodeText(rawSubject) : "(无主题)");

        // 3. 解析发件人
        Address[] froms = msg.getFrom();
        if (froms != null && froms.length > 0) {
            InternetAddress addr = (InternetAddress) froms[0];
            String personal = addr.getPersonal();
            if (personal != null) {
                try {
                    personal = MimeUtility.decodeText(personal);
                } catch (Exception e) {
                    log.warn("解码发件人姓名失败: {}", personal);
                }
            }
            String pureEmail = addr.getAddress();
            entity.setFromEmail(personal != null ? personal + " <" + pureEmail + ">" : pureEmail);
            entity.setFromName(pureEmail);
        }

        entity.setToEmail(toEmail);
        entity.setSendTime(msg.getSentDate() != null ? msg.getSentDate() : new Date());

        // 4. 内容与附件分离处理
        List<String> attachments = new ArrayList<>();
        String finalContent = getMailContent(msg, attachments, baseSavePath);

        entity.setContent(finalContent);
        entity.setHasAttachments(!attachments.isEmpty());
        entity.setAttachments(String.join(",", attachments));

        return entity;
    }

    private static String getMailContent(Part part, List<String> attachments, String baseSavePath) throws Exception {
        if (part.isMimeType("text/plain")) {
            return (String) part.getContent();
        }
        if (part.isMimeType("text/html")) {
            return (String) part.getContent();
        }
        if (part.isMimeType("multipart/*")) {
            Multipart mp = (Multipart) part.getContent();
            String plainText = null;
            for (int i = 0; i < mp.getCount(); i++) {
                BodyPart bp = mp.getBodyPart(i);
                if (isAttachment(bp)) {
                    saveAttachment(bp, attachments, baseSavePath);
                    continue;
                }
                if (bp.isMimeType("text/plain")) {
                    plainText = (String) bp.getContent();
                } else if (bp.isMimeType("text/html")) {
                    return (String) bp.getContent();
                } else if (bp.isMimeType("multipart/*")) {
                    String s = getMailContent(bp, attachments, baseSavePath);
                    if (s != null) return s;
                }
            }
            return plainText;
        }
        return "";
    }

    private static boolean isAttachment(Part part) throws MessagingException {
        String disp = part.getDisposition();
        return (disp != null && (disp.equalsIgnoreCase(Part.ATTACHMENT) || disp.equalsIgnoreCase(Part.INLINE)));
    }

    private static void saveAttachment(Part part, List<String> attachments, String baseSavePath) throws Exception {
        String rawFileName = part.getFileName();
        if (rawFileName == null) return;
        String fileName = MimeUtility.decodeText(rawFileName);
        String dateDir = new java.text.SimpleDateFormat("yyyyMMdd").format(new Date());
        String saveFolder = baseSavePath + File.separator + dateDir;
        File dir = new File(saveFolder);
        if (!dir.exists()) dir.mkdirs();
        String safeFileName = fileName.replaceAll("[\\\\/:*?\"<>|]", "_");
        String savedFileName = UUID.randomUUID().toString().substring(0, 8) + "_" + safeFileName;
        String fullPath = saveFolder + File.separator + savedFileName;
        try (InputStream is = part.getInputStream();
             OutputStream os = new FileOutputStream(fullPath)) {
            byte[] buffer = new byte[8192];
            int len;
            while ((len = is.read(buffer)) != -1) {
                os.write(buffer, 0, len);
            }
        }
        attachments.add(dateDir + "/" + savedFileName);
    }
}