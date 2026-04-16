package com.business.emailbusiness.repository;

import com.business.emailbusiness.model.InboxEmail;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * 收件箱邮件数据库操作层 (JPA)
 * 适配多用户隔离、商机自动化关联及统计报表
 */
@Repository
public interface InboxEmailRepository extends JpaRepository<InboxEmail, Long>, JpaSpecificationExecutor<InboxEmail> {

    /**
     * 1. 幂等性检查
     */
    boolean existsByMessageIdAndToEmail(String messageId, String toEmail);

    /**
     * 2. 移入垃圾箱
     */
    @Modifying
    @Transactional
    @Query("UPDATE InboxEmail e SET e.deletedStatus = 1 WHERE e.id = :id AND e.toEmail = :toEmail")
    int moveToTrashById(@Param("id") Long id, @Param("toEmail") String toEmail);

    /**
     * 3. 标记已读
     */
    @Modifying
    @Transactional
    @Query("UPDATE InboxEmail e SET e.isRead = true WHERE e.id = :id AND e.toEmail = :toEmail")
    int markAsRead(@Param("id") Long id, @Param("toEmail") String toEmail);

    /**
     * 4. 更新星标状态
     */
    @Modifying
    @Transactional
    @Query("UPDATE InboxEmail e SET e.isStarred = :isStarred WHERE e.id = :id AND e.toEmail = :toEmail")
    int updateStarredStatus(@Param("id") Long id, @Param("isStarred") Boolean isStarred, @Param("toEmail") String toEmail);

    /**
     * 5. 获取全部列表 (隔离查询)
     */
    List<InboxEmail> findByToEmailAndDeletedStatus(String toEmail, Integer deletedStatus);

    Page<InboxEmail> findByToEmailAndDeletedStatus(String toEmail, Integer deletedStatus, Pageable pageable);

    /**
     * 6. 分页查询星标邮件
     */
    Page<InboxEmail> findByToEmailAndIsStarredTrueAndDeletedStatus(String toEmail, Integer deletedStatus, Pageable pageable);

    /**
     * 7. 统计数量 (解决 StatisticsController 报错的核心方法)
     */
    long countByToEmailAndDeletedStatus(String toEmail, Integer deletedStatus);

    /**
     * 8. 统计未读数
     */
    long countByToEmailAndIsReadFalseAndDeletedStatus(String toEmail, Integer deletedStatus);

    /**
     * 9. 一键已读
     */
    @Modifying
    @Transactional
    @Query("UPDATE InboxEmail e SET e.isRead = true WHERE e.toEmail = :toEmail AND e.isRead = false AND e.deletedStatus = 0")
    int markAllAsRead(@Param("toEmail") String toEmail);

    /**
     * 10. 彻底删除
     */
    @Modifying
    @Transactional
    @Query("DELETE FROM InboxEmail e WHERE e.id = :id AND e.toEmail = :toEmail")
    void deleteByIdAndToEmail(@Param("id") Long id, @Param("toEmail") String toEmail);

    /**
     * 11. 还原邮件
     */
    @Modifying
    @Transactional
    @Query("UPDATE InboxEmail e SET e.deletedStatus = 0 WHERE e.id = :id AND e.toEmail = :toEmail")
    int restoreFromTrash(@Param("id") Long id, @Param("toEmail") String toEmail);

    /**
     * ⭐ 12. 会话追踪自动化：根据 Message-ID 查找商机 ID
     * 用于回信时自动“继承”父邮件的商机归属
     */
    @Query("SELECT e.opportunityId FROM InboxEmail e WHERE e.messageId = :messageId")
    Long findOpportunityIdByMessageId(@Param("messageId") String messageId);

    /**
     * 13. 根据 Message-ID 获取单条邮件记录
     */
    Optional<InboxEmail> findTopByMessageId(String messageId);

    /**
     * ⭐ 14. 商机历程追踪：物理隔离增强版
     * 支持通过 opportunity_id (物理隔离) 或 bizName (关键词回退) 查询
     */
    @Query(value = "SELECT * FROM inbox_email e WHERE " +
            "e.from_email LIKE CONCAT('%', :fromEmail, '%') " +
            "AND e.to_email = :toEmail " +
            "AND e.deleted_status = 0 " +
            "AND (" +
            "  (:oppId IS NOT NULL AND e.opportunity_id = :oppId) " +
            "  OR " +
            "  (:oppId IS NULL AND (" +
            "    :bizName IS NULL OR :bizName = '' " +
            "    OR e.subject LIKE CONCAT('%', :bizName, '%') " +
            "    OR e.content LIKE CONCAT('%', :bizName, '%')" +
            "  ))" +
            ") " +
            "ORDER BY e.send_time DESC", nativeQuery = true)
    List<InboxEmail> findRelatedEmails(@Param("fromEmail") String fromEmail,
                                       @Param("toEmail") String toEmail,
                                       @Param("bizName") String bizName,
                                       @Param("oppId") Long oppId);
}