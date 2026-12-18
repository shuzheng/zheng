package com.zheng.common.util;

import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * JDBC工具类
 * Created by ZhangShuzheng on 2017/1/10.
 */
public class JdbcUtil {

	// 定义数据库的链接
	private Connection conn;
	// 定义sql语句的执行对象
	private PreparedStatement pstmt;
	// 定义查询返回的结果集合
	private ResultSet rs;

	// 初始化
	public JdbcUtil(String driver, String url, String username, String password) {
		try {
			Class.forName(driver);
			conn = DriverManager.getConnection(url, username, password);
			System.out.println("数据库连接成功");
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	// 更新数据
	public boolean updateByParams(String sql, List params) throws SQLException {
		// 影响行数
		int result = -1;
		// 重复调用时先关掉上一次留下的语句，避免 PreparedStatement 泄漏
		closeStatement();
		try {
			pstmt = conn.prepareStatement(sql);
			int index = 1;
			// 填充sql语句中的占位符
			if (null != params && !params.isEmpty()) {
				for (int i = 0; i < params.size(); i ++) {
					pstmt.setObject(index ++, params.get(i));
				}
			}
			result = pstmt.executeUpdate();
			return result > 0 ? true : false;
		} finally {
			// 本次语句执行完即关闭，不再等到 release()
			closeStatement();
		}
	}

	// 查询多条记录
	public List<Map> selectByParams(String sql, List params) throws SQLException {
		List<Map> list = new ArrayList<> ();
		int index = 1;
		closeStatement();
		try {
			pstmt = conn.prepareStatement(sql);
			if (null != params && !params.isEmpty()) {
				for (int i = 0; i < params.size(); i ++) {
					pstmt.setObject(index++, params.get(i));
				}
			}
			rs = pstmt.executeQuery();
			ResultSetMetaData metaData = rs.getMetaData();
			int colsLen = metaData.getColumnCount();
			while (rs.next()) {
				Map map = new HashMap(colsLen);
				for (int i = 0; i < colsLen; i ++) {
					String columnName = metaData.getColumnName(i + 1);
					Object columnValue = rs.getObject(columnName);
					if (null == columnValue) {
						columnValue = "";
					}
					map.put(columnName, columnValue);
				}
				list.add(map);
			}
			return list;
		} finally {
			closeStatement();
		}
	}

	// 关闭当前 ResultSet 和 PreparedStatement。某一个关闭失败时继续关闭另一个。
	private void closeStatement() {
		closeQuietly(rs);
		rs = null;
		closeQuietly(pstmt);
		pstmt = null;
	}

	private static void closeQuietly(AutoCloseable resource) {
		if (null == resource) {
			return;
		}
		try {
			resource.close();
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	// 释放连接
	public void release() {
		closeStatement();
		closeQuietly(conn);
		conn = null;
		System.out.println("释放数据库连接");
	}

}
