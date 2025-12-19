-- phpMyAdmin SQL Dump
-- version 5.2.1
-- https://www.phpmyadmin.net/
--
-- Máy chủ: 127.0.0.1
-- Thời gian đã tạo: Th12 19, 2025 lúc 01:02 AM
-- Phiên bản máy phục vụ: 10.4.32-MariaDB
-- Phiên bản PHP: 8.2.12

SET SQL_MODE = "NO_AUTO_VALUE_ON_ZERO";
START TRANSACTION;
SET time_zone = "+00:00";


/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!40101 SET NAMES utf8mb4 */;

--
-- Cơ sở dữ liệu: `chatappdb`
--

-- --------------------------------------------------------

--
-- Cấu trúc bảng cho bảng `blocked_users`
--

CREATE TABLE `blocked_users` (
  `block_id` int(11) NOT NULL,
  `blocker_user_id` int(11) NOT NULL,
  `blocked_user_id` int(11) NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Cấu trúc bảng cho bảng `dm_messages`
--

CREATE TABLE `dm_messages` (
  `msg_id` int(11) NOT NULL,
  `from_user_id` int(11) NOT NULL,
  `to_user_id` int(11) NOT NULL,
  `content` text NOT NULL,
  `sent_at` datetime DEFAULT current_timestamp(),
  `file_id` int(11) DEFAULT NULL,
  `is_read` tinyint(1) DEFAULT 0,
  `read_at` timestamp NULL DEFAULT NULL,
  `is_deleted` tinyint(1) DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Đang đổ dữ liệu cho bảng `dm_messages`
--

INSERT INTO `dm_messages` (`msg_id`, `from_user_id`, `to_user_id`, `content`, `sent_at`, `file_id`, `is_read`, `read_at`, `is_deleted`) VALUES
(32, 2, 1, 'hello', '2025-12-16 00:03:45', NULL, 0, NULL, 0),
(33, 1, 2, 'hello', '2025-12-16 00:04:24', NULL, 0, NULL, 0),
(34, 1, 2, 'chào bạn', '2025-12-16 00:04:29', NULL, 0, NULL, 0),
(35, 2, 1, 'ăn tối chưa', '2025-12-16 00:10:24', NULL, 0, NULL, 0),
(36, 2, 1, 'ăn tối chưa', '2025-12-16 00:10:30', NULL, 0, NULL, 0),
(37, 1, 2, 'ăn chưa', '2025-12-16 00:10:52', NULL, 0, NULL, 0),
(38, 2, 1, 'ăn rồi, có j ko', '2025-12-16 00:16:50', NULL, 0, NULL, 0),
(39, 2, 1, 'đi gs25 ko', '2025-12-16 00:24:58', NULL, 0, NULL, 0),
(40, 1, 2, 'ok đi nè', '2025-12-16 00:26:06', NULL, 0, NULL, 0),
(41, 2, 1, 'aaaa', '2025-12-16 00:27:04', NULL, 0, NULL, 0),
(42, 1, 2, 'go', '2025-12-16 00:27:29', NULL, 0, NULL, 0),
(43, 1, 2, 'e', '2025-12-16 00:29:13', NULL, 0, NULL, 0),
(44, 2, 1, 'oke', '2025-12-16 00:29:21', NULL, 0, NULL, 0),
(45, 1, 2, 'ol', '2025-12-16 00:29:33', NULL, 0, NULL, 0),
(46, 1, 2, 'chào bạn', '2025-12-16 00:33:18', NULL, 0, NULL, 0),
(47, 2, 1, 'heloo', '2025-12-16 01:00:24', NULL, 0, NULL, 0),
(48, 2, 1, 'ê', '2025-12-16 01:09:36', NULL, 0, NULL, 0),
(49, 1, 2, 's', '2025-12-16 01:09:41', NULL, 0, NULL, 0),
(50, 2, 1, 'xin chao', '2025-12-16 01:17:48', NULL, 0, NULL, 0),
(51, 2, 1, 'aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa', '2025-12-16 02:23:06', NULL, 0, NULL, 0),
(52, 2, 1, 'aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa', '2025-12-16 02:23:14', NULL, 0, NULL, 0),
(53, 1, 2, 'aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa', '2025-12-16 02:37:29', NULL, 0, NULL, 0),
(54, 2, 1, 'Đã gửi file: Ghe-ngoi-xe-limousine-19-cho-boc-bang-da.jpg', '2025-12-16 03:23:00', 2, 0, NULL, 0),
(55, 2, 1, 'Đã gửi file: dcar-limousine-19-cho-7.jpg', '2025-12-16 03:37:18', 3, 0, NULL, 0),
(56, 2, 1, 'Đã gửi file: Ghe-ngoi-xe-limousine-19-cho-boc-bang-da.jpg', '2025-12-16 03:38:43', 4, 0, NULL, 0),
(57, 2, 1, 'Đã gửi file: dcar-limousine-19-cho-7.jpg', '2025-12-16 03:56:01', 5, 0, NULL, 0),
(58, 2, 1, 'Đã gửi file: Ghe-ngoi-xe-limousine-19-cho-boc-bang-da.jpg', '2025-12-16 03:56:41', 6, 0, NULL, 0),
(59, 2, 1, 'Đã gửi file: kich-thuoc-xe-45-cho-4.jpg', '2025-12-16 04:10:27', 7, 0, NULL, 0),
(60, 2, 1, 'Đã gửi file: dcar-limousine-19-cho-7.jpg', '2025-12-16 04:30:25', 8, 0, NULL, 0),
(61, 2, 1, 'ok', '2025-12-16 04:30:37', NULL, 0, NULL, 0),
(62, 2, 1, 'Đã gửi file: 963555-73a07361.jpg', '2025-12-16 04:36:41', 9, 0, NULL, 0),
(63, 2, 1, 'Đã gửi file: Ghe-ngoi-xe-limousine-19-cho-boc-bang-da.jpg', '2025-12-16 04:51:28', 10, 0, NULL, 0),
(64, 1, 2, 'chào bạn', '2025-12-18 14:26:55', NULL, 0, NULL, 0),
(65, 2, 1, '💻', '2025-12-18 14:45:46', NULL, 0, NULL, 0),
(66, 1, 2, '😂', '2025-12-18 14:53:19', NULL, 0, NULL, 0),
(67, 1, 2, '😊', '2025-12-18 15:00:35', NULL, 0, NULL, 0),
(68, 1, 2, '😊', '2025-12-18 15:03:22', NULL, 0, NULL, 0),
(69, 1, 2, '😆😆😆😆', '2025-12-18 15:03:32', NULL, 0, NULL, 0),
(70, 2, 1, 'hehee', '2025-12-18 15:42:04', NULL, 0, NULL, 0),
(71, 1, 2, 'ủa', '2025-12-18 15:42:32', NULL, 0, NULL, 0),
(72, 2, 1, 'hê lô', '2025-12-18 15:47:54', NULL, 0, NULL, 0),
(73, 2, 1, 'chào bạn', '2025-12-18 15:49:12', NULL, 0, NULL, 0),
(74, 2, 1, 'ê', '2025-12-18 15:52:14', NULL, 0, NULL, 0),
(75, 2, 1, 'ê', '2025-12-18 15:57:52', NULL, 0, NULL, 0),
(76, 1, 2, 'chào cậu', '2025-12-18 16:06:31', NULL, 0, NULL, 0),
(77, 2, 1, 'ê', '2025-12-18 16:14:57', NULL, 0, NULL, 0),
(78, 2, 1, 'ê', '2025-12-18 16:15:33', NULL, 0, NULL, 0),
(79, 2, 1, 'ê', '2025-12-18 16:20:33', NULL, 0, NULL, 0),
(80, 2, 1, 'ê', '2025-12-18 16:20:44', NULL, 0, NULL, 0),
(81, 1, 2, 'ê', '2025-12-18 16:23:33', NULL, 0, NULL, 0),
(82, 2, 1, 'ê', '2025-12-18 16:28:42', NULL, 0, NULL, 0),
(83, 2, 1, 'ê', '2025-12-18 16:28:55', NULL, 0, NULL, 0),
(84, 1, 2, 'ê', '2025-12-18 16:29:01', NULL, 0, NULL, 0),
(85, 3, 1, 'ê', '2025-12-18 17:49:21', NULL, 0, NULL, 0),
(86, 3, 1, 'lỗi bo tròn màu tím', '2025-12-18 17:49:54', NULL, 0, NULL, 0),
(87, 3, 1, 'ê', '2025-12-18 17:55:14', NULL, 0, NULL, 0),
(88, 2, 1, 'ê', '2025-12-18 17:55:20', NULL, 0, NULL, 0),
(89, 1, 3, 'ê', '2025-12-18 17:55:25', NULL, 0, NULL, 0),
(90, 3, 1, 'ê', '2025-12-18 18:03:18', NULL, 0, NULL, 0),
(91, 1, 3, 'ê', '2025-12-18 18:03:37', NULL, 0, NULL, 0),
(92, 2, 1, 'ê', '2025-12-18 18:03:44', NULL, 0, NULL, 0),
(93, 1, 3, 'ổn chưa', '2025-12-18 18:05:58', NULL, 0, NULL, 0),
(94, 3, 2, 'ê', '2025-12-18 18:07:52', NULL, 0, NULL, 0),
(95, 2, 3, 'ê', '2025-12-18 18:14:45', NULL, 0, NULL, 0),
(96, 2, 3, 'ê', '2025-12-18 18:23:35', NULL, 0, NULL, 0),
(97, 2, 3, 'ê', '2025-12-18 18:23:36', NULL, 0, NULL, 0),
(98, 2, 3, 'ê', '2025-12-18 18:23:37', NULL, 0, NULL, 0),
(99, 2, 3, 'ê', '2025-12-18 18:23:38', NULL, 0, NULL, 0),
(100, 3, 2, 'dày lên là hết', '2025-12-18 18:23:57', NULL, 0, NULL, 0),
(101, 2, 1, 'www', '2025-12-18 18:50:16', NULL, 0, NULL, 0),
(102, 2, 1, 'êy', '2025-12-18 19:30:00', NULL, 0, NULL, 0),
(103, 1, 2, 'hả', '2025-12-18 19:30:03', NULL, 0, NULL, 0),
(104, 2, 1, 'ủa', '2025-12-18 19:31:26', NULL, 0, NULL, 0),
(105, 2, 1, 'aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa', '2025-12-18 20:54:49', NULL, 0, NULL, 0),
(106, 2, 1, 'alo', '2025-12-18 20:55:02', NULL, 0, NULL, 1),
(107, 1, 2, 'hả', '2025-12-18 21:04:31', NULL, 0, NULL, 0),
(108, 2, 1, 'kcj', '2025-12-18 21:04:38', NULL, 0, NULL, 1),
(109, 2, 1, 'kcj', '2025-12-18 21:11:42', NULL, 0, NULL, 1),
(110, 2, 1, 'hả', '2025-12-18 21:14:29', NULL, 0, NULL, 0),
(111, 2, 3, 'hả', '2025-12-18 21:14:37', NULL, 0, NULL, 0),
(112, 2, 1, 'aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa', '2025-12-18 21:14:53', NULL, 0, NULL, 0),
(113, 2, 3, 'aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa', '2025-12-18 21:15:13', NULL, 0, NULL, 0),
(114, 1, 3, 'hả', '2025-12-18 21:15:32', NULL, 0, NULL, 0),
(115, 1, 3, 'aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa', '2025-12-18 21:16:06', NULL, 0, NULL, 0),
(116, 1, 2, 'ê', '2025-12-18 22:33:58', NULL, 0, NULL, 0),
(117, 2, 1, 'ê', '2025-12-18 22:45:57', NULL, 0, NULL, 0),
(118, 2, 1, 'ê', '2025-12-18 22:46:04', NULL, 0, NULL, 0),
(119, 2, 1, 'e', '2025-12-18 22:47:40', NULL, 0, NULL, 0),
(120, 2, 1, 'e', '2025-12-18 22:47:52', NULL, 0, NULL, 0),
(121, 2, 1, 'ee', '2025-12-18 22:47:55', NULL, 0, NULL, 0),
(122, 1, 2, 'ê', '2025-12-18 23:08:30', NULL, 0, NULL, 0),
(123, 2, 1, 'ê', '2025-12-18 23:08:52', NULL, 0, NULL, 0),
(124, 2, 1, 'ê', '2025-12-18 23:08:56', NULL, 0, NULL, 0),
(125, 1, 2, 'ê', '2025-12-19 00:20:37', NULL, 0, NULL, 0),
(126, 1, 2, 'e', '2025-12-19 00:28:05', NULL, 0, NULL, 0),
(127, 1, 2, 'Đã gửi file: dcar-limousine-19-cho-7.jpg', '2025-12-19 04:01:02', 11, 0, NULL, 0),
(128, 2, 1, 'ủa', '2025-12-19 04:02:59', NULL, 0, NULL, 0),
(129, 2, 1, 'ủa', '2025-12-19 04:03:30', NULL, 0, NULL, 0),
(130, 1, 2, 'hehe', '2025-12-19 04:13:35', NULL, 0, NULL, 0),
(131, 1, 3, 'hehe', '2025-12-19 04:13:49', NULL, 0, NULL, 0),
(132, 1, 2, 'Đã gửi file: dcar-limousine-19-cho-7.jpg', '2025-12-19 04:14:15', 11, 0, NULL, 0),
(133, 1, 3, 'Đã gửi file: dcar-limousine-19-cho-7.jpg', '2025-12-19 04:14:24', 11, 0, NULL, 0),
(134, 1, 2, 'ê', '2025-12-19 04:56:25', NULL, 0, NULL, 0),
(135, 2, 1, 'xin chao', '2025-12-19 05:41:27', NULL, 0, NULL, 0),
(136, 1, 2, 'hello', '2025-12-19 05:41:37', NULL, 0, NULL, 0),
(137, 1, 2, 'oke', '2025-12-19 05:42:17', NULL, 0, NULL, 0),
(138, 2, 1, 'hello', '2025-12-19 05:42:49', NULL, 0, NULL, 0),
(139, 1, 2, 'e', '2025-12-19 06:13:54', NULL, 0, NULL, 0),
(140, 2, 1, 'xin chao', '2025-12-19 06:14:01', NULL, 0, NULL, 0),
(141, 2, 1, 'hello', '2025-12-19 06:14:18', NULL, 0, NULL, 0),
(142, 1, 2, 'oke', '2025-12-19 06:14:35', NULL, 0, NULL, 0),
(143, 1, 2, 'an com chua', '2025-12-19 06:14:59', NULL, 0, NULL, 0),
(144, 1, 2, 'ENC:yiBOVbdXLEufrCaZ:tiXusWTVwNCn0thtbvN30TofCqn9Lkx0Eiz9yCEcIQV+ag==', '2025-12-19 06:17:38', NULL, 0, NULL, 0),
(145, 1, 3, 'ENC:+S+NuJHJjnqpnVl8:7SDQgltXyyu8laKq2I4+vCce3ILJ', '2025-12-19 06:20:07', NULL, 0, NULL, 0),
(146, 1, 3, 'ENC:+jKTkExKOb9h0aZ3:LfWMJaH77oq2Zrw20VuFe0V5lOvH0Q4=', '2025-12-19 06:21:41', NULL, 0, NULL, 0),
(147, 1, 2, 'ENC:vXdYeg/xotfIdVeW:MqZQ+6MapgLpfWsqrCjDNN6CSuptQblCZzTyDlHy', '2025-12-19 06:32:36', NULL, 0, NULL, 0),
(148, 1, 2, 'ENC:mq/+CYTlEGqB+zDA:XmbueXgN+AlxhZvDr0AZHvHTtSA=', '2025-12-19 06:33:45', NULL, 0, NULL, 0),
(149, 1, 2, 'ENC:pXVZxK/4W2ek2lna:eg+lN1X1tudPRkMv0M4ZO3U7G074klo=', '2025-12-19 06:34:32', NULL, 0, NULL, 0),
(150, 2, 3, 'ENC:sOlxQvoRpfMBCB5L:+8nihmNuA8w/Bj4nJIJcIOYBaNoXBmo=', '2025-12-19 06:44:59', NULL, 0, NULL, 0),
(151, 3, 2, 'ENC:NJplYR9mh9f4aW9i:4bhSMZyqWWNXB9IaYr80GxvjVY+IF4+LwuiH', '2025-12-19 06:45:07', NULL, 0, NULL, 0),
(152, 1, 2, 'ENC:v7nr6S40Icb7/i/G:2gZhkENApYrqlfo9Lgl/sd8=', '2025-12-19 06:53:53', NULL, 0, NULL, 0),
(153, 1, 2, 'ENC:eiPI46VU2stUjhcU:wNdON+mdBElg1pH4lVvpNHVdfu+ejpFsZlzQ', '2025-12-19 06:54:10', NULL, 0, NULL, 0),
(154, 1, 3, 'ENC:hsIFW4TaeKRFn5FZ:mvM727MF3Z1DLATKGGquKEtS', '2025-12-19 06:54:19', NULL, 0, NULL, 0),
(155, 1, 3, 'Đã gửi file: Screenshot (7).png', '2025-12-19 06:54:43', 12, 0, NULL, 1),
(156, 1, 2, 'Đã gửi file: Screenshot (7).png', '2025-12-19 06:55:16', 13, 0, NULL, 1),
(157, 1, 2, 'Đã gửi file: Screenshot (4).png', '2025-12-19 06:55:42', 14, 0, NULL, 0),
(158, 2, 3, 'ENC:3Rex47x683dfsKT+:x+WuBYebDltZi53ZBHQsRiI=', '2025-12-19 06:56:11', NULL, 0, NULL, 0),
(159, 2, 1, 'ENC:9HChJdIKk10AQ9Pt:Cp2Wi/Z2SmsTgkOeKZmXJBan7A==', '2025-12-19 06:56:36', NULL, 0, NULL, 0),
(160, 1, 3, 'ENC:6COFqq6GfvAJx4cW:hou1169OgjZ5A765U7xzQLtl', '2025-12-19 06:57:13', NULL, 0, NULL, 0),
(161, 1, 3, 'Đã gửi file: Screenshot (5).png', '2025-12-19 06:57:24', 15, 0, NULL, 0),
(162, 1, 2, 'bai lam oke do ba', '2025-12-19 07:00:53', NULL, 0, NULL, 0);

-- --------------------------------------------------------

--
-- Cấu trúc bảng cho bảng `files`
--

CREATE TABLE `files` (
  `file_id` int(11) NOT NULL,
  `file_name` varchar(255) NOT NULL,
  `file_path` varchar(500) NOT NULL,
  `file_size` bigint(20) NOT NULL,
  `file_type` varchar(100) DEFAULT NULL,
  `uploaded_by_user_id` int(11) NOT NULL,
  `message_id` int(11) DEFAULT NULL,
  `message_type` enum('dm','group') DEFAULT 'dm',
  `created_at` timestamp NOT NULL DEFAULT current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Đang đổ dữ liệu cho bảng `files`
--

INSERT INTO `files` (`file_id`, `file_name`, `file_path`, `file_size`, `file_type`, `uploaded_by_user_id`, `message_id`, `message_type`, `created_at`) VALUES
(1, 'Screenshot 2025-09-17 082801.png', 'C:\\Users\\Admin\\Documents\\NetBeansProjects\\ChatServerApp\\uploads\\1765816987461_Screenshot 2025-09-17 082801.png', 591176, 'image/png', 1, NULL, 'dm', '2025-12-15 16:43:07'),
(2, 'Ghe-ngoi-xe-limousine-19-cho-boc-bang-da.jpg', 'uploads/1765830180442_Ghe-ngoi-xe-limousine-19-cho-boc-bang-da.jpg', 155349, 'image/jpeg', 2, NULL, 'dm', '2025-12-15 20:23:00'),
(3, 'dcar-limousine-19-cho-7.jpg', 'uploads/1765831038960_dcar-limousine-19-cho-7.jpg', 52497, 'image/jpeg', 2, NULL, 'dm', '2025-12-15 20:37:18'),
(4, 'Ghe-ngoi-xe-limousine-19-cho-boc-bang-da.jpg', 'uploads/1765831123013_Ghe-ngoi-xe-limousine-19-cho-boc-bang-da.jpg', 155349, 'image/jpeg', 2, NULL, 'dm', '2025-12-15 20:38:43'),
(5, 'dcar-limousine-19-cho-7.jpg', 'uploads/1765832161950_dcar-limousine-19-cho-7.jpg', 52497, 'image/jpeg', 2, NULL, 'dm', '2025-12-15 20:56:01'),
(6, 'Ghe-ngoi-xe-limousine-19-cho-boc-bang-da.jpg', 'uploads/1765832201867_Ghe-ngoi-xe-limousine-19-cho-boc-bang-da.jpg', 155349, 'image/jpeg', 2, NULL, 'dm', '2025-12-15 20:56:41'),
(7, 'kich-thuoc-xe-45-cho-4.jpg', 'uploads/1765833027091_kich-thuoc-xe-45-cho-4.jpg', 50901, 'image/jpeg', 2, NULL, 'dm', '2025-12-15 21:10:27'),
(8, 'dcar-limousine-19-cho-7.jpg', 'uploads/1765834225708_dcar-limousine-19-cho-7.jpg', 52497, 'image/jpeg', 2, NULL, 'dm', '2025-12-15 21:30:25'),
(9, '963555-73a07361.jpg', 'uploads/1765834601078_963555-73a07361.jpg', 157596, 'image/jpeg', 2, NULL, 'dm', '2025-12-15 21:36:41'),
(10, 'Ghe-ngoi-xe-limousine-19-cho-boc-bang-da.jpg', 'uploads/1765835488181_Ghe-ngoi-xe-limousine-19-cho-boc-bang-da.jpg', 155349, 'image/jpeg', 2, NULL, 'dm', '2025-12-15 21:51:28'),
(11, 'dcar-limousine-19-cho-7.jpg', 'uploads/1766091288300_dcar-limousine-19-cho-7.jpg', 52497, 'image/jpeg', 1, NULL, 'dm', '2025-12-18 20:54:48'),
(12, 'Screenshot (7).png', 'uploads/1766102083411_Screenshot (7).png', 2324439, 'image/png', 1, NULL, 'dm', '2025-12-18 23:54:43'),
(13, 'Screenshot (7).png', 'uploads/1766102116274_Screenshot (7).png', 2324439, 'image/png', 1, NULL, 'dm', '2025-12-18 23:55:16'),
(14, 'Screenshot (4).png', 'uploads/1766102142404_Screenshot (4).png', 3440204, 'image/png', 1, NULL, 'dm', '2025-12-18 23:55:42'),
(15, 'Screenshot (5).png', 'uploads/1766102244354_Screenshot (5).png', 2590577, 'image/png', 1, NULL, 'dm', '2025-12-18 23:57:24');

-- --------------------------------------------------------

--
-- Cấu trúc bảng cho bảng `groups`
--

CREATE TABLE `groups` (
  `group_id` int(11) NOT NULL,
  `group_name` varchar(255) NOT NULL,
  `group_description` text DEFAULT NULL,
  `created_by_user_id` int(11) NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  `updated_at` timestamp NOT NULL DEFAULT current_timestamp() ON UPDATE current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Đang đổ dữ liệu cho bảng `groups`
--

INSERT INTO `groups` (`group_id`, `group_name`, `group_description`, `created_by_user_id`, `created_at`, `updated_at`) VALUES
(1, 'LTM', NULL, 1, '2025-12-18 20:50:00', '2025-12-18 20:50:00');

-- --------------------------------------------------------

--
-- Cấu trúc bảng cho bảng `group_members`
--

CREATE TABLE `group_members` (
  `member_id` int(11) NOT NULL,
  `group_id` int(11) NOT NULL,
  `user_id` int(11) NOT NULL,
  `role` enum('admin','member') DEFAULT 'member',
  `joined_at` timestamp NOT NULL DEFAULT current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Đang đổ dữ liệu cho bảng `group_members`
--

INSERT INTO `group_members` (`member_id`, `group_id`, `user_id`, `role`, `joined_at`) VALUES
(1, 1, 1, 'admin', '2025-12-18 20:50:00'),
(2, 1, 2, 'member', '2025-12-18 20:50:00'),
(4, 1, 3, 'member', '2025-12-18 20:50:52');

-- --------------------------------------------------------

--
-- Cấu trúc bảng cho bảng `group_messages`
--

CREATE TABLE `group_messages` (
  `message_id` int(11) NOT NULL,
  `group_id` int(11) NOT NULL,
  `from_user_id` int(11) NOT NULL,
  `content` text NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  `file_id` int(11) DEFAULT NULL,
  `is_deleted` tinyint(1) DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Đang đổ dữ liệu cho bảng `group_messages`
--

INSERT INTO `group_messages` (`message_id`, `group_id`, `from_user_id`, `content`, `created_at`, `file_id`, `is_deleted`) VALUES
(1, 1, 1, 'chào các bạn', '2025-12-18 20:50:16', NULL, 0),
(2, 1, 1, 'chào nhá', '2025-12-18 20:51:16', NULL, 0),
(3, 1, 3, 'chào', '2025-12-18 20:52:10', NULL, 0),
(4, 1, 2, 'chào', '2025-12-18 20:52:14', NULL, 0),
(5, 1, 1, '😎', '2025-12-18 20:54:34', NULL, 0),
(6, 1, 1, 'Đã gửi file: dcar-limousine-19-cho-7.jpg', '2025-12-18 20:54:48', 11, 1),
(7, 1, 1, 'ủa', '2025-12-18 21:02:41', NULL, 1),
(8, 1, 2, 'ủa', '2025-12-18 21:07:19', NULL, 1),
(9, 1, 1, 'hehe', '2025-12-18 21:13:29', NULL, 1),
(10, 1, 1, 'hehe', '2025-12-18 21:14:04', NULL, 1),
(11, 1, 1, 'ê', '2025-12-18 21:47:11', NULL, 0),
(12, 1, 3, 'ê', '2025-12-18 21:47:27', NULL, 0),
(13, 1, 3, 'fe', '2025-12-18 21:47:42', NULL, 0),
(14, 1, 1, 'ê', '2025-12-18 21:47:45', NULL, 0),
(15, 1, 3, 'ENC:Pec053QbBj98KXHB:80lC0QHVvrgiJYA3kAVptFpGR6izXx0/', '2025-12-18 23:20:47', NULL, 0),
(16, 1, 1, 'ENC:O0EtobT73LKbOnLV:BWvv4kC7rvSA4NTiln9qCWc=', '2025-12-18 23:34:04', NULL, 0),
(17, 1, 1, 'ENC:Q+jc3xKUSPtS8pcK:28diZdcmLelQ2PcY97oo9utTseaxqA==', '2025-12-18 23:34:08', NULL, 0),
(18, 1, 2, 'ENC:fCvUcNmmmuajHzlF:umodMdlrIFFw4U8pz/jH6tdbVQ==', '2025-12-18 23:34:21', NULL, 0);

-- --------------------------------------------------------

--
-- Cấu trúc bảng cho bảng `message_reactions`
--

CREATE TABLE `message_reactions` (
  `reaction_id` int(11) NOT NULL,
  `message_id` int(11) NOT NULL,
  `user_id` int(11) NOT NULL,
  `reaction_type` varchar(20) NOT NULL,
  `message_type` enum('dm','group') NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Cấu trúc bảng cho bảng `users`
--

CREATE TABLE `users` (
  `user_id` int(11) NOT NULL,
  `username` varchar(50) NOT NULL,
  `password_hash` varchar(255) NOT NULL,
  `created_at` datetime DEFAULT current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Đang đổ dữ liệu cho bảng `users`
--

INSERT INTO `users` (`user_id`, `username`, `password_hash`, `created_at`) VALUES
(1, 'nhan', '123', '2025-12-15 19:58:10'),
(2, 'quang', '123', '2025-12-15 19:58:55'),
(3, 'long', '123', '2025-12-15 20:52:03');

-- --------------------------------------------------------

--
-- Cấu trúc bảng cho bảng `user_settings`
--

CREATE TABLE `user_settings` (
  `setting_id` int(11) NOT NULL,
  `user_id` int(11) NOT NULL,
  `theme` varchar(20) DEFAULT 'light',
  `notification_enabled` tinyint(1) DEFAULT 1,
  `auto_login` tinyint(1) DEFAULT 0,
  `updated_at` timestamp NOT NULL DEFAULT current_timestamp() ON UPDATE current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Chỉ mục cho các bảng đã đổ
--

--
-- Chỉ mục cho bảng `blocked_users`
--
ALTER TABLE `blocked_users`
  ADD PRIMARY KEY (`block_id`),
  ADD UNIQUE KEY `unique_block` (`blocker_user_id`,`blocked_user_id`),
  ADD KEY `idx_blocked` (`blocked_user_id`),
  ADD KEY `idx_blocker` (`blocker_user_id`);

--
-- Chỉ mục cho bảng `dm_messages`
--
ALTER TABLE `dm_messages`
  ADD PRIMARY KEY (`msg_id`),
  ADD KEY `from_user_id` (`from_user_id`),
  ADD KEY `to_user_id` (`to_user_id`),
  ADD KEY `idx_file` (`file_id`),
  ADD KEY `idx_read` (`is_read`),
  ADD KEY `idx_is_deleted` (`is_deleted`);
ALTER TABLE `dm_messages` ADD FULLTEXT KEY `ft_content` (`content`);

--
-- Chỉ mục cho bảng `files`
--
ALTER TABLE `files`
  ADD PRIMARY KEY (`file_id`),
  ADD KEY `idx_uploaded_by` (`uploaded_by_user_id`),
  ADD KEY `idx_message` (`message_id`,`message_type`);

--
-- Chỉ mục cho bảng `groups`
--
ALTER TABLE `groups`
  ADD PRIMARY KEY (`group_id`),
  ADD KEY `idx_created_by` (`created_by_user_id`);

--
-- Chỉ mục cho bảng `group_members`
--
ALTER TABLE `group_members`
  ADD PRIMARY KEY (`member_id`),
  ADD UNIQUE KEY `unique_member` (`group_id`,`user_id`),
  ADD KEY `idx_group` (`group_id`),
  ADD KEY `idx_user` (`user_id`);

--
-- Chỉ mục cho bảng `group_messages`
--
ALTER TABLE `group_messages`
  ADD PRIMARY KEY (`message_id`),
  ADD KEY `idx_group` (`group_id`),
  ADD KEY `idx_from_user` (`from_user_id`),
  ADD KEY `idx_created_at` (`created_at`),
  ADD KEY `idx_file` (`file_id`),
  ADD KEY `idx_group_id` (`group_id`);
ALTER TABLE `group_messages` ADD FULLTEXT KEY `ft_content` (`content`);

--
-- Chỉ mục cho bảng `message_reactions`
--
ALTER TABLE `message_reactions`
  ADD PRIMARY KEY (`reaction_id`),
  ADD UNIQUE KEY `unique_reaction` (`message_id`,`user_id`,`message_type`),
  ADD KEY `idx_message` (`message_id`,`message_type`),
  ADD KEY `idx_user` (`user_id`);

--
-- Chỉ mục cho bảng `users`
--
ALTER TABLE `users`
  ADD PRIMARY KEY (`user_id`),
  ADD UNIQUE KEY `username` (`username`);

--
-- Chỉ mục cho bảng `user_settings`
--
ALTER TABLE `user_settings`
  ADD PRIMARY KEY (`setting_id`),
  ADD UNIQUE KEY `user_id` (`user_id`);

--
-- AUTO_INCREMENT cho các bảng đã đổ
--

--
-- AUTO_INCREMENT cho bảng `blocked_users`
--
ALTER TABLE `blocked_users`
  MODIFY `block_id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=12;

--
-- AUTO_INCREMENT cho bảng `dm_messages`
--
ALTER TABLE `dm_messages`
  MODIFY `msg_id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=163;

--
-- AUTO_INCREMENT cho bảng `files`
--
ALTER TABLE `files`
  MODIFY `file_id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=16;

--
-- AUTO_INCREMENT cho bảng `groups`
--
ALTER TABLE `groups`
  MODIFY `group_id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=2;

--
-- AUTO_INCREMENT cho bảng `group_members`
--
ALTER TABLE `group_members`
  MODIFY `member_id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=5;

--
-- AUTO_INCREMENT cho bảng `group_messages`
--
ALTER TABLE `group_messages`
  MODIFY `message_id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=19;

--
-- AUTO_INCREMENT cho bảng `message_reactions`
--
ALTER TABLE `message_reactions`
  MODIFY `reaction_id` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT cho bảng `users`
--
ALTER TABLE `users`
  MODIFY `user_id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=4;

--
-- AUTO_INCREMENT cho bảng `user_settings`
--
ALTER TABLE `user_settings`
  MODIFY `setting_id` int(11) NOT NULL AUTO_INCREMENT;

--
-- Các ràng buộc cho các bảng đã đổ
--

--
-- Các ràng buộc cho bảng `blocked_users`
--
ALTER TABLE `blocked_users`
  ADD CONSTRAINT `fk_blocked` FOREIGN KEY (`blocked_user_id`) REFERENCES `users` (`user_id`) ON DELETE CASCADE,
  ADD CONSTRAINT `fk_blocker` FOREIGN KEY (`blocker_user_id`) REFERENCES `users` (`user_id`) ON DELETE CASCADE;

--
-- Các ràng buộc cho bảng `dm_messages`
--
ALTER TABLE `dm_messages`
  ADD CONSTRAINT `dm_messages_ibfk_1` FOREIGN KEY (`from_user_id`) REFERENCES `users` (`user_id`),
  ADD CONSTRAINT `dm_messages_ibfk_2` FOREIGN KEY (`to_user_id`) REFERENCES `users` (`user_id`);

--
-- Các ràng buộc cho bảng `files`
--
ALTER TABLE `files`
  ADD CONSTRAINT `files_ibfk_1` FOREIGN KEY (`uploaded_by_user_id`) REFERENCES `users` (`user_id`) ON DELETE CASCADE;

--
-- Các ràng buộc cho bảng `groups`
--
ALTER TABLE `groups`
  ADD CONSTRAINT `groups_ibfk_1` FOREIGN KEY (`created_by_user_id`) REFERENCES `users` (`user_id`) ON DELETE CASCADE;

--
-- Các ràng buộc cho bảng `group_members`
--
ALTER TABLE `group_members`
  ADD CONSTRAINT `group_members_ibfk_1` FOREIGN KEY (`group_id`) REFERENCES `groups` (`group_id`) ON DELETE CASCADE,
  ADD CONSTRAINT `group_members_ibfk_2` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`) ON DELETE CASCADE;

--
-- Các ràng buộc cho bảng `group_messages`
--
ALTER TABLE `group_messages`
  ADD CONSTRAINT `group_messages_ibfk_1` FOREIGN KEY (`group_id`) REFERENCES `groups` (`group_id`) ON DELETE CASCADE,
  ADD CONSTRAINT `group_messages_ibfk_2` FOREIGN KEY (`from_user_id`) REFERENCES `users` (`user_id`) ON DELETE CASCADE;

--
-- Các ràng buộc cho bảng `user_settings`
--
ALTER TABLE `user_settings`
  ADD CONSTRAINT `user_settings_ibfk_1` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`) ON DELETE CASCADE;
COMMIT;

/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
