-- MySQL dump 10.13  Distrib 8.0.36, for Win64 (x86_64)
--
-- Host: 127.0.0.1    Database: work_time_flex
-- ------------------------------------------------------
-- Server version	8.0.23

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Table structure for table `attendance_correction_requests`
--

DROP TABLE IF EXISTS `attendance_correction_requests`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `attendance_correction_requests` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '申請ID',
  `user_id` int NOT NULL COMMENT '申請者ユーザーID（users.id）',
  `work_date` date NOT NULL COMMENT '修正対象日',
  `requested_clock_in` datetime DEFAULT NULL COMMENT '希望出勤日時',
  `requested_clock_out` datetime DEFAULT NULL COMMENT '希望退勤日時',
  `requested_break_minutes` int NOT NULL DEFAULT '0' COMMENT '希望休憩合計（分）',
  `requested_status` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'LEFT' COMMENT '希望ステータス（BEFORE_WORK / WORKING / BREAKING / LEFT）',
  `reason` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '申請理由',
  `status` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'PENDING' COMMENT '申請状態（PENDING / APPROVED / REJECTED）',
  `reviewed_by` int DEFAULT NULL COMMENT '承認・却下した管理者ID（users.id）',
  `reviewed_at` datetime DEFAULT NULL COMMENT '承認・却下日時',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '申請日時',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新日時',
  PRIMARY KEY (`id`),
  KEY `idx_correction_user_date` (`user_id`,`work_date`),
  KEY `idx_correction_status_created` (`status`,`created_at`),
  KEY `fk_correction_reviewer` (`reviewed_by`),
  CONSTRAINT `fk_correction_reviewer` FOREIGN KEY (`reviewed_by`) REFERENCES `users` (`id`),
  CONSTRAINT `fk_correction_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='勤怠修正申請テーブル';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `attendance_correction_requests`
--

LOCK TABLES `attendance_correction_requests` WRITE;
/*!40000 ALTER TABLE `attendance_correction_requests` DISABLE KEYS */;
INSERT INTO `attendance_correction_requests` VALUES (1,4,'2026-11-18','2026-11-18 14:50:00','2026-11-18 20:30:00',60,'LEFT','打刻失念','APPROVED',4,'2026-11-24 11:33:26','2026-11-24 11:33:14','2026-11-24 11:33:26');
/*!40000 ALTER TABLE `attendance_correction_requests` ENABLE KEYS */;
UNLOCK TABLES;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-11-26 14:14:56
