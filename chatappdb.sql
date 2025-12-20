-- phpMyAdmin SQL Dump
-- version 5.2.1
-- https://www.phpmyadmin.net/
--
-- Máy chủ: 127.0.0.1
-- Thời gian đã tạo: Th12 20, 2025 lúc 09:57 AM
-- Phiên bản máy phục vụ: 10.4.32-MariaDB
-- Phiên bản PHP: 8.0.30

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
(135, 1, 2, 'lô', '2025-12-19 18:19:20', NULL, 0, NULL, 0),
(136, 1, 2, 'ENC:OaWOlGBU6ZGo94qY:4TWkaMg859DbWaD31xzlXef/', '2025-12-19 19:18:50', NULL, 0, NULL, 0),
(137, 2, 1, 'ENC:bafq084M6wdvWDtq:ExQBw23eKNFavBVCULdniKU6', '2025-12-19 19:19:56', NULL, 0, NULL, 0),
(138, 2, 1, 'Đã gửi file: dcar-limousine-19-cho-7.jpg', '2025-12-19 19:25:31', 12, 0, NULL, 0),
(139, 1, 2, 'ENC:PH3AEfbRqzVRORVf:wtvl9RTBOq6JZvZivQ2h2FqT', '2025-12-19 19:28:17', NULL, 0, NULL, 0),
(140, 1, 2, 'Đã gửi file: Ghe-ngoi-xe-limousine-19-cho-boc-bang-da.jpg', '2025-12-19 19:28:43', 13, 0, NULL, 0),
(141, 1, 2, 'Đã gửi file: Screenshot 2025-11-14 205124.png', '2025-12-19 19:29:06', 14, 0, NULL, 0),
(142, 1, 2, 'ENC:onupMHq+Fg5qwTGd:2dt8ijZwA0nMNSJZDbGhPNU=', '2025-12-19 19:29:13', NULL, 0, NULL, 0),
(143, 1, 2, 'ENC:VnmAeC9Gi+5zZaID:hG/876Xr1TvSsXAGHp6e5u5Y', '2025-12-19 19:30:44', NULL, 0, NULL, 0),
(144, 1, 2, 'ENC:1VMIUqIPGQQaXpfB:W0L5CLU+dI0nptdYEylYYDD7pw==', '2025-12-19 19:34:29', NULL, 0, NULL, 0),
(145, 1, 2, 'ENC:z3eOTx6yNRnA27Ya:YaJQXAk3Stenh+fgouHK2zeH20U=', '2025-12-19 19:41:10', NULL, 0, NULL, 0),
(146, 1, 2, 'ENC:6XvzJEPY2S6Mt1bj:itgY5/uDVOmZIXGC848JCSxqFtHSyMwm', '2025-12-19 19:42:35', NULL, 0, NULL, 0),
(147, 1, 2, 'Đã gửi file: Plant App Chat.txt', '2025-12-19 19:44:26', 15, 0, NULL, 0),
(148, 1, 2, 'ENC:EL3MbM6xG+H4nYOH:yvRVqW2tLr2HmxvxAX8lNwfNUWgScg==', '2025-12-19 19:51:41', NULL, 0, NULL, 0),
(149, 1, 2, 'Đã gửi file: 963555-73a07361.jpg', '2025-12-19 19:52:00', 16, 0, NULL, 0),
(150, 1, 2, 'ENC:FlTkqSzq3sLjogJp:9Ox4NhYZnaVqHeNrHM0FF5LzZKGu2WToSK79Bnx2jC6BY13GCE4pzkMlzzbhYEs7tK8Kt0cXDjrKR8dz8du2JFk=', '2025-12-19 20:03:15', 17, 0, NULL, 0),
(151, 1, 2, 'ENC:DV1KIWJMZPwmOnRC:H8ZnhybfPFdeDjr/Un8Yw3/2eRUlvo32Cyn4dpAco8HP6nc7NgEMckJ26BBiBrHzfTZA8xTJ8Yh/tMg=', '2025-12-19 20:04:20', 18, 0, NULL, 0),
(152, 1, 2, 'ê', '2025-12-19 20:04:48', NULL, 0, NULL, 0),
(153, 1, 2, 'ENC:FEpphzjno9JFuaoW:nk3UyfpjNCaBAsz+q96QmJkmNysIO2UQ43707GwHt+QJovLe7l0xqrwYmrKhJ7WJC+3O/qCEdmGToQrS1vRRxt4=', '2025-12-19 20:14:18', 19, 0, NULL, 0),
(154, 1, 2, 'Đã gửi file: Screenshot 2025-09-18 023339.png', '2025-12-19 20:14:51', 20, 0, NULL, 0),
(155, 1, 2, 'ENC:0Jl7pfw4f15VQrl2:z7xPhuvBtAPuRSevL3i39sYkMCk=', '2025-12-19 20:16:48', NULL, 0, NULL, 0),
(156, 3, 2, 'ENC:ZsdNh1TIL5G7S4dX:UrhXYER6c5V86rTnB5wfbGIJL5U=', '2025-12-19 20:16:57', NULL, 0, NULL, 0),
(157, 1, 2, 'ENC:Mud5uSfA8Y4d+g8s:KCJESNbnlrmOCCOZtbjmjAFd', '2025-12-19 20:20:28', NULL, 0, NULL, 0),
(158, 3, 2, 'ENC:VtTwXJdL55kCp1Xk:a5tahPAmDaFIFRmuQcBzxXo+', '2025-12-19 20:21:01', NULL, 0, NULL, 0),
(159, 1, 2, 'ENC:QbDiafJsjg378jWt:f/z77//Bz0BUeMei7WWmasLl', '2025-12-19 20:47:02', NULL, 0, NULL, 0),
(160, 3, 2, 'ENC:scUbUO0+dGoKFLkB:twoLbxnGh9TOuU9GQdka4Beu', '2025-12-19 20:47:19', NULL, 0, NULL, 0),
(161, 1, 2, 'ENC:QkffHTDqDwzr29gB:+paUfBCR4NqOC+GKflXjKWdu', '2025-12-19 21:01:16', NULL, 0, NULL, 0),
(162, 3, 2, 'ENC:upLfiEViyum2VfRj:NOCYUwj19qke+vE5VTfpXzY5', '2025-12-19 21:01:24', NULL, 0, NULL, 0),
(163, 1, 2, 'ENC:vZl6pIwHVxLrY74M:50mR/rSf9xDu7hxOow6JmsoJ', '2025-12-19 21:02:20', NULL, 0, NULL, 0),
(164, 1, 2, 'ENC:PJtS0Kgotachxmdg:LYh3p6x6mU9G4duXZJVfSuB1', '2025-12-19 21:02:46', NULL, 0, NULL, 0),
(165, 4, 2, 'ENC:oiBLrzjPYpLhgUwk:Z60iUNVbRdlhusnh2HXLLAWUzMsXBAcWq/kk', '2025-12-19 21:06:30', NULL, 0, NULL, 0),
(166, 2, 4, 'ENC:3eL6ApMogcRvIa7y:QiHTa1ToYbl4bPFod13naniUXyOaE7Qftj1p', '2025-12-19 21:06:43', NULL, 0, NULL, 0),
(167, 4, 2, 'ENC:jVJ/1wGgSdkfDcj8:s9Td62+bjc2y3X0MI07lVO0zfKE=', '2025-12-19 21:06:52', NULL, 0, NULL, 0),
(168, 2, 4, 'ENC:vwYoFNdXpgFptTv2:cn9/iy99eV/7/ZPmLMo2Q3HHa10=', '2025-12-19 21:06:57', NULL, 0, NULL, 0),
(169, 4, 2, 'ENC:HJYmEtv/8177aJr7:Rd+KRf4vClFE63PJMC0JnJZ9JKETerabLuCwPBGx/R6gw+i0tWr6Oe+pZ1bPMNJfnJJtgnubgdSsR0i4', '2025-12-19 21:07:06', 21, 0, NULL, 1),
(170, 4, 2, 'ENC:FE18m5lMVTlTOQHC:5A8ssR54vnBcyuvdOtTMDyqJBw==', '2025-12-19 21:07:34', NULL, 0, NULL, 0),
(171, 4, 3, 'ENC:FE18m5lMVTlTOQHC:5A8ssR54vnBcyuvdOtTMDyqJBw==', '2025-12-19 21:07:44', NULL, 0, NULL, 0),
(172, 2, 1, 'ENC:CdYsudiFMzxmiaoX:vTZBOxHxpCLGXBUV1USsGKzj', '2025-12-20 12:15:53', NULL, 0, NULL, 0),
(173, 1, 2, 'ENC:oA/49iq6S393qCzt:TW6FuNuyTCghZ9xXvvjnz/4E4b0=', '2025-12-20 12:16:20', NULL, 0, NULL, 0),
(174, 2, 1, 'ENC:74VapZPQC2OZVaZL:XWNunHQGyY+RTwa5edJP+R+/', '2025-12-20 12:22:52', NULL, 0, NULL, 0),
(175, 1, 2, 'ENC:kqKTPvK/HxIQmG8X:iIIrofJjhjP/cvE//sDyGvwz', '2025-12-20 12:26:43', NULL, 0, NULL, 0),
(176, 2, 1, 'ENC:geKDYB2nvbp6+t7J:bYIjtfzdWFoCxyQwi5En8tcIZec=', '2025-12-20 12:26:45', NULL, 0, NULL, 0),
(177, 2, 1, 'ENC:jzhlhyA+x3qagWQy:VeET9FDSQKBeiXc9GlS5lWkJ', '2025-12-20 12:26:55', NULL, 0, NULL, 0),
(178, 1, 2, 'ENC:vUgC3wuMCTO1CE+8:5fyaRM0mxB5dXl6qY0jR/JYq4wY=', '2025-12-20 12:26:57', NULL, 0, NULL, 0),
(179, 2, 1, 'ENC:tD6aFhryaDMwkLEx:VSM/CH4pepqUgn/3n358qMcq', '2025-12-20 12:32:22', NULL, 0, NULL, 0),
(180, 2, 1, 'ENC:q8VqPKFzvzNRhNy5:a5NMigPoZ3eNcFFCtipPh2Rt', '2025-12-20 12:37:48', NULL, 0, NULL, 0),
(181, 2, 1, 'ENC:vku7aQoc/z9khAXF:AnWAMEtBRC2xQRu1++LGwtJB', '2025-12-20 12:42:52', NULL, 0, NULL, 0),
(182, 2, 1, 'ENC:1Ab29q23dEhmM0zf:vwTsM0vXRxk4NtUH6qClJRgh', '2025-12-20 12:46:40', NULL, 0, NULL, 0),
(183, 2, 1, 'ENC:CdzUqE5SFASUPbdC:7FAXk06kxPW1kCWUn/4DE5sL', '2025-12-20 12:52:44', NULL, 0, NULL, 0),
(184, 2, 1, 'ENC:RclxL0kBfRZd26Gj:B8C6UmOzZD2z1MU9rX1hEw4Z', '2025-12-20 12:53:49', NULL, 0, NULL, 0),
(185, 2, 1, 'ENC:LMx1CAiR/CUuy8lx:7QynS3Loh4iioyga1XYJdj9G', '2025-12-20 13:05:01', NULL, 0, NULL, 0),
(186, 2, 1, 'ENC:dNXP5IIr/SGQ6VSi:0yhR4TUsdkU3+gRWTO7GGLKH', '2025-12-20 13:05:50', NULL, 0, NULL, 0),
(187, 2, 1, 'ENC:2SNQRKzGEp8wRb9R:U5IQ1mGHz/U5bRv1fe1Fz1Xe', '2025-12-20 13:09:33', NULL, 0, NULL, 0),
(188, 2, 1, 'ENC:iRsUziQNFiSPrvTq:5PZEpROQ9F78iSu9ELjIljqL', '2025-12-20 13:13:46', NULL, 0, NULL, 0),
(189, 2, 1, 'ENC:752PWtODRuiUvCVR:bgU5quFmyPor3w95hOAMGCrG', '2025-12-20 13:21:02', NULL, 0, NULL, 0),
(190, 2, 1, 'ENC:e6i3GLzq6K6hMweu:jOwhKQeneTo9zYZEaHV18J7I', '2025-12-20 13:36:03', NULL, 0, NULL, 0),
(191, 2, 1, 'ENC:MEhulVw97XUfyCR7:D75J+SaLcrqNt+lW5MXaqbGkPg==', '2025-12-20 13:36:47', NULL, 0, NULL, 0),
(192, 1, 2, 'ENC:tEMMiimC9AH5WIpc:9kLmxL+xLWKLIx6lU3El6zxNT88=', '2025-12-20 13:36:50', NULL, 0, NULL, 0),
(193, 2, 1, 'ENC:5ja+Q0FZrsOVacYR:X7CabEqhu2JBGZ78cO+y9g8Ku6U=', '2025-12-20 13:36:52', NULL, 0, NULL, 0),
(194, 2, 1, 'ENC:uXf2NkWtPj8RBgqv:MTR1cqTLAxeY7Gj5e7A0szYH', '2025-12-20 13:43:06', NULL, 0, NULL, 0),
(195, 2, 1, 'ENC:h1qxmu4ci1GfzmJ/:ubHCJRr3dWjgxIejkLWjVK2s', '2025-12-20 13:50:43', NULL, 0, NULL, 0),
(196, 2, 1, 'ENC:Wb/QOgWsgceKZLzF:1BLSwMgz/UV+AnHmVM5t4KjG', '2025-12-20 13:55:15', NULL, 0, NULL, 0),
(197, 3, 4, 'ENC:L8m6jtA2eXO2pqF0:bhN/4lLV3oXZCw6rZ7n71oRI', '2025-12-20 14:12:03', NULL, 0, NULL, 0);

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
(12, 'dcar-limousine-19-cho-7.jpg', 'uploads/1766147131348_dcar-limousine-19-cho-7.jpg', 52497, 'image/jpeg', 2, NULL, 'dm', '2025-12-19 12:25:31'),
(13, 'Ghe-ngoi-xe-limousine-19-cho-boc-bang-da.jpg', 'uploads/1766147323190_Ghe-ngoi-xe-limousine-19-cho-boc-bang-da.jpg', 155349, 'image/jpeg', 1, NULL, 'dm', '2025-12-19 12:28:43'),
(14, 'Screenshot 2025-11-14 205124.png', 'uploads/1766147346053_Screenshot 2025-11-14 205124.png', 171147, 'image/png', 1, NULL, 'dm', '2025-12-19 12:29:06'),
(15, 'Plant App Chat.txt', 'uploads/1766148266459_Plant App Chat.txt', 271, 'text/plain', 1, NULL, 'dm', '2025-12-19 12:44:26'),
(16, '963555-73a07361.jpg', 'uploads/1766148720766_963555-73a07361.jpg', 157596, 'image/jpeg', 1, NULL, 'dm', '2025-12-19 12:52:00'),
(17, 'Screenshot 2025-09-17 195735.png', 'uploads/1766149395776_Screenshot 2025-09-17 195735.png', 221830, 'image/png', 1, NULL, 'dm', '2025-12-19 13:03:15'),
(18, 'kich-thuoc-xe-45-cho-4.jpg', 'uploads/1766149460913_kich-thuoc-xe-45-cho-4.jpg', 50901, 'image/jpeg', 1, NULL, 'dm', '2025-12-19 13:04:20'),
(19, 'Screenshot 2025-09-18 003156.png', 'uploads/1766150058037_Screenshot 2025-09-18 003156.png', 234742, 'image/png', 1, NULL, 'dm', '2025-12-19 13:14:18'),
(20, 'Screenshot 2025-09-18 023339.png', 'uploads/1766150091963_Screenshot 2025-09-18 023339.png', 213270, 'image/png', 1, NULL, 'dm', '2025-12-19 13:14:51'),
(21, 'dcar-limousine-19-cho-7.jpg', 'uploads/1766153226839_dcar-limousine-19-cho-7.jpg', 52497, 'image/jpeg', 4, NULL, 'dm', '2025-12-19 14:07:06');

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
(9, 'LTM', NULL, 1, '2025-12-19 16:30:18', '2025-12-19 16:30:18'),
(10, 'Alpha', NULL, 1, '2025-12-19 16:30:56', '2025-12-19 16:30:56'),
(11, 'Gamming', NULL, 1, '2025-12-19 16:31:59', '2025-12-19 16:31:59'),
(12, 'Bunny', NULL, 1, '2025-12-19 16:33:21', '2025-12-19 16:33:21');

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
(26, 9, 1, 'admin', '2025-12-19 16:30:18'),
(27, 9, 2, 'member', '2025-12-19 16:30:18'),
(28, 9, 3, 'member', '2025-12-19 16:30:18'),
(29, 10, 1, 'admin', '2025-12-19 16:30:56'),
(30, 10, 2, 'member', '2025-12-19 16:30:56'),
(31, 10, 3, 'member', '2025-12-19 16:30:56'),
(32, 11, 1, 'admin', '2025-12-19 16:31:59'),
(33, 11, 2, 'member', '2025-12-19 16:31:59'),
(34, 11, 3, 'member', '2025-12-19 16:31:59'),
(35, 12, 1, 'admin', '2025-12-19 16:33:21'),
(36, 12, 2, 'member', '2025-12-19 16:33:21'),
(37, 12, 3, 'member', '2025-12-19 16:33:21');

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
(23, 9, 1, 'ENC:9AsF1KDegovL9k5U:+OXoaYWB7kE6e+oLfgO4yqJ1', '2025-12-19 16:30:25', NULL, 0),
(24, 9, 2, 'ENC:Lm1tYtmy3nUvvvB8:SshxNpAencEaGHwXvwLTKFDyL+Y=', '2025-12-19 16:30:31', NULL, 0),
(25, 9, 3, 'ENC:WxyosZ/KhDX5mge8:UwGyvPhepZ3MXWyTt8/WDzA1vVQ=', '2025-12-19 16:30:33', NULL, 0),
(26, 10, 1, 'ENC:a4Gs+8Nq5mJEMvI4:XttEMecXou+9iXrBHek1YDpv', '2025-12-19 16:31:03', NULL, 0),
(27, 10, 2, 'ENC:71uqbX3EUTOLtGl5:EfkYwj8TbGqQa7x5M1ZOxQwWIsk=', '2025-12-19 16:31:12', NULL, 0),
(28, 10, 3, 'ENC:gDG9kxjpT3nqVWsA:JNLJI3DeVMxJnPIKGGXGlAc=', '2025-12-19 16:31:16', NULL, 0),
(29, 11, 1, 'ENC:2cvgHK5BYA/dRadp:I/J+PnlqhwlffZarHl6eUePM', '2025-12-19 16:32:03', NULL, 0),
(30, 11, 2, 'ENC:khs2bMX2VlVQBq97:1yvEzKezrhG/7nxXKVRDM4s5exTbBQ==', '2025-12-19 16:32:09', NULL, 0),
(31, 11, 3, 'ENC:+sOSs4EWxPtCJrGG:HbMIfwD3Ck7Rr7APOWUkUtvyX2FbRPbSSRoT', '2025-12-19 16:32:26', NULL, 0),
(32, 12, 1, 'ENC:XNMHFjhHtJLY963y:nnu+xlJreHpC98wU9czcATjIlQ==', '2025-12-19 16:33:28', NULL, 0),
(33, 12, 2, 'ENC:KPShSPc1dCfhPRo+:BECNfFrNZjyLpN8NgO7ZX7/PuoJJrpGf', '2025-12-19 16:33:36', NULL, 0),
(34, 12, 3, 'ENC:GVfIeuKaMAtwLE82:4nCrq5HF+X9fX6N1anrzpQ3oYA==', '2025-12-19 16:33:43', NULL, 0);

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
(3, 'long', '123', '2025-12-15 20:52:03'),
(4, 'nhan2', '123', '2025-12-19 21:05:00'),
(5, 'nhan3', '123', '2025-12-20 00:07:56');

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
  MODIFY `msg_id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=198;

--
-- AUTO_INCREMENT cho bảng `files`
--
ALTER TABLE `files`
  MODIFY `file_id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=22;

--
-- AUTO_INCREMENT cho bảng `groups`
--
ALTER TABLE `groups`
  MODIFY `group_id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=13;

--
-- AUTO_INCREMENT cho bảng `group_members`
--
ALTER TABLE `group_members`
  MODIFY `member_id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=38;

--
-- AUTO_INCREMENT cho bảng `group_messages`
--
ALTER TABLE `group_messages`
  MODIFY `message_id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=35;

--
-- AUTO_INCREMENT cho bảng `message_reactions`
--
ALTER TABLE `message_reactions`
  MODIFY `reaction_id` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT cho bảng `users`
--
ALTER TABLE `users`
  MODIFY `user_id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=6;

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
-- Các ràng buộc cho bảng `message_reactions`
--
ALTER TABLE `message_reactions`
  ADD CONSTRAINT `fk_reaction_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`) ON DELETE CASCADE;

--
-- Các ràng buộc cho bảng `user_settings`
--
ALTER TABLE `user_settings`
  ADD CONSTRAINT `user_settings_ibfk_1` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`) ON DELETE CASCADE;
COMMIT;

/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
