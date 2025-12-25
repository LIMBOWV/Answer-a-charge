CREATE TABLE `systemlog` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `opUser_id` bigint(20) DEFAULT NULL COMMENT '操作人ID',
  `opTime` datetime DEFAULT NULL COMMENT '操作时间',
  `opIp` varchar(255) DEFAULT NULL COMMENT '登录IP',
  `function` varchar(255) DEFAULT NULL COMMENT '执行的方法',
  `params` text COMMENT '执行参数',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8;
