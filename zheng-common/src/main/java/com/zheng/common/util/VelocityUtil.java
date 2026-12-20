package com.zheng.common.util;

import org.apache.commons.io.output.FileWriterWithEncoding;
import org.apache.commons.lang3.StringUtils;
import org.apache.velocity.Template;
import org.apache.velocity.VelocityContext;
import org.apache.velocity.app.VelocityEngine;

import java.io.File;
import java.util.Properties;

/**
 * Velocity工具类
 * Created by ZhangShuzheng on 2017/1/10.
 */
public class VelocityUtil {

	/**
	 * 根据模板生成文件
	 * @param inputVmFilePath 模板路径
	 * @param outputFilePath 输出文件路径
	 * @param context
	 * @throws Exception
	 */
	public static void generate(String inputVmFilePath, String outputFilePath, VelocityContext context) throws Exception {
		if (StringUtils.isBlank(inputVmFilePath)) {
			throw new IllegalArgumentException("inputVmFilePath must not be blank");
		}
		if (StringUtils.isBlank(outputFilePath)) {
			throw new IllegalArgumentException("outputFilePath must not be blank");
		}
		Properties properties = new Properties();
		properties.setProperty(VelocityEngine.FILE_RESOURCE_LOADER_PATH, getPath(inputVmFilePath));
		// Velocity 2.x 与 1.7 的默认行为有差异，按官方升级说明开启 1.7 兼容模式，保证生成结果与原来一致
		properties.setProperty("introspector.conversion_handler.class", "none");
		properties.setProperty("parser.space_gobbling", "bc");
		properties.setProperty("directive.if.empty_check", "false");
		properties.setProperty("parser.allow_hyphen_in_identifiers", "true");
		properties.setProperty("velocimacro.enable_bc_mode", "true");
		// 使用独立 VelocityEngine 实例而非全局单例 Velocity.init()，
		// 避免首次初始化后后续不同模板目录的调用被忽略，导致 ResourceNotFoundException
		VelocityEngine engine = new VelocityEngine();
		engine.init(properties);
		Template template = engine.getTemplate(getFile(inputVmFilePath), "utf-8");
		File outputFile = new File(outputFilePath);
		File parentDir = outputFile.getParentFile();
		if (parentDir != null && !parentDir.exists() && !parentDir.mkdirs() && !parentDir.exists()) {
			throw new IllegalStateException("Failed to create output directory: " + parentDir.getAbsolutePath());
		}
		VelocityContext effectiveContext = context != null ? context : new VelocityContext();
		// 使用 try-with-resources，保证 template.merge 抛异常时也能关闭文件输出流
		try (FileWriterWithEncoding writer = new FileWriterWithEncoding(outputFile, "utf-8")) {
			template.merge(effectiveContext, writer);
		}
	}

	/**
	 * 根据文件绝对路径获取目录
	 * @param filePath
	 * @return
	 */
	public static String getPath(String filePath) {
		String path = "";
		if (StringUtils.isNotBlank(filePath)) {
			int separatorIndex = Math.max(filePath.lastIndexOf('/'), filePath.lastIndexOf('\\'));
			if (separatorIndex >= 0) {
				path = filePath.substring(0, separatorIndex + 1);
			}
		}
		return path;
	}

	/**
	 * 根据文件绝对路径获取文件
	 * @param filePath
	 * @return
	 */
	public static String getFile(String filePath) {
		String file = "";
		if (StringUtils.isNotBlank(filePath)) {
			int separatorIndex = Math.max(filePath.lastIndexOf('/'), filePath.lastIndexOf('\\'));
			file = separatorIndex >= 0 ? filePath.substring(separatorIndex + 1) : filePath;
		}
		return file;
	}

}
