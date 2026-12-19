package com.zheng.common.util;


import javax.servlet.http.HttpServletRequest;

/**
 * 分页实体类
 * @author shuzheng
 * @date 2016年7月6日 下午6:05:00
 */
public class Paginator {

	// 总记录数
	private long total = 0L;
	// 当前页数
	private int page = 1;
	// 总页数
	private long totalPage = 1;
	// 每页记录数
	private int rows = 10;
	// 最多显示分页页码数
	private int step = 5;
	// 分页参数名称，用于支持一个页面多个分页功能
	private String param = "page";
	// 项目路径
	private String url = "";
	// 当前页所有参数
	private String query = "";

	public Paginator() {

	}

	public Paginator(long total, int page, int rows, HttpServletRequest request) {
		setTotal(total);
		setPage(page);
		setRows(rows);
		if (request != null) {
			setUrl(request.getRequestURI());
			setQuery(request.getQueryString());
		}
	}

	public long getTotal() {
		return total;
	}

	public void setTotal(long total) {
		this.total = total < 0 ? 0L : total;
		this.initTotalPage();
	}

	public int getPage() {
		return page;
	}

	public void setPage(int page) {
		this.page = page;
	}

	public long getTotalPage() {
		return totalPage;
	}

	public void setTotalPage(long totalPage) {
		this.totalPage = totalPage;
	}

	public int getRows() {
		return rows;
	}

	public void setRows(int rows) {
		if (rows < 1) {
			rows = 10;
		}
		// 设置个最大记录数，限制单页记录过多
		if (rows > 10000) {
			rows = 10000;
		}
		this.rows = rows;
		this.initTotalPage();
	}

	public int getStep() {
		return step;
	}

	public void setStep(int step) {
		this.step = step < 1 ? 1 : step;
	}

	public String getParam() {
		return param;
	}

	public void setParam(String param) {
		this.param = (param == null || param.isEmpty()) ? "page" : param;
	}

	public String getUrl() {
		return url;
	}

	public void setUrl(String url) {
		this.url = url == null ? "" : url;
	}

	public String getQuery() {
		return query;
	}

	public void setQuery(String query) {
		this.query = query;
	}

	/**
	 * 初始化分页信息
	 */
	public void initTotalPage() {
		if (rows < 1) {
			rows = 10;
		}
		if (total < 0) {
			total = 0L;
		}
		totalPage = (total % rows) == 0 ? (total / rows) : ((total / rows) + 1);
		if (page > totalPage) {
			page = (int) totalPage;
		}
		if (page < 1) {
			page = 1;
		}
	}

	/**
	 * 生成简单的分页页面内容
	 * @return
	 */
	public String getHtml() {
		String baseUrl = url == null ? "" : url;
		String paramName = (param == null || param.isEmpty()) ? "page" : param;
		if (query != null && !query.isEmpty()) {
			StringBuilder params = new StringBuilder();
			String[] querys = query.split("&");
			for (int i = 0; i < querys.length; i++) {
				String segment = querys[i];
				if (segment.isEmpty() || segment.equals(paramName) || segment.startsWith(paramName + "=")) {
					continue;
				}
				if (params.length() > 0) {
					params.append("&");
				}
				params.append(segment);
			}
			if (params.length() > 0) {
				baseUrl += (baseUrl.contains("?") ? "&" : "?") + params.toString();
			}
		}

		int safeRows = rows < 1 ? 10 : rows;
		long safeTotal = total < 0 ? 0L : total;
		int safeStep = step < 1 ? 1 : step;

		int pageCount = (int) Math.ceil((double) safeTotal / safeRows);// 求总页数
		if (pageCount <= 1) {
			return "";
		}
		if (page > pageCount) {
			page = pageCount;// 如果分页变量大总页数，则将分页变量设计为总页数
		}
		if (page <= 0) {
			page = 1;// 如果分页变量小于１,则将分页变量设为１
		}

		// 结果html
		StringBuilder pages = new StringBuilder();

		// 显示上一页
		if (page > 1) {
			pages.append("<a class=\"prev\" href=\"").append(buildPageHref(baseUrl, paramName, page - 1)).append("\">上一页</a>\n");
		} else {
			// 特定需求可隐藏
			pages.append("<a class=\"prev\" href=\"javascript:;\" style=\"color:#ccc\">上一页</a>\n");
		}
		// 如果总页数大于要显示的个数，则拼接显示
		if (pageCount > safeStep) {
			// 显示分页码
			int listBegin = (page - (int) Math.floor((double) safeStep / 2));// 从第几页开始显示分页信息
			if (listBegin < 1) {
				listBegin = 1;
			}
			// 显示第1页
			if (listBegin >= 2) {
				pages.append("<a href=\"").append(buildPageHref(baseUrl, paramName, 1)).append("\">1</a> ... \n");
			}
			// 当前页数右侧还有未显示页码时
			if (pageCount - page >= page - listBegin) {
				for (int i = listBegin; i < (listBegin + safeStep); i++) {
					if (i != page) {
						pages.append("<a href=\"").append(buildPageHref(baseUrl, paramName, i)).append("\">").append(i).append("</a>\n");
					} else {
						pages.append("<span class=\"current\">").append(i).append("</span>\n");
					}
				}
				// 显示最后1页
				if (listBegin + safeStep <= pageCount) {
					pages.append(" ... <a href=\"").append(buildPageHref(baseUrl, paramName, pageCount)).append("\">").append(pageCount).append("</a>\n");
				}
			} else { // 显示最后剩余的几个页码
				for (int i = (pageCount - safeStep) + 1; i <= pageCount; i++) {
					if (i != page) {
						pages.append("<a href=\"").append(buildPageHref(baseUrl, paramName, i)).append("\">").append(i).append("</a>\n");
					} else {
						pages.append("<span class=\"current\">").append(i).append("</span>\n");
					}
				}
			}
		} else { // 总页数小于等于step时，直接显示
			for (int i = 1; i <= pageCount; i++) {
				if (i != page) {
					pages.append("<a href=\"").append(buildPageHref(baseUrl, paramName, i)).append("\">").append(i).append("</a>\n");
				} else {
					pages.append("<span class=\"current\">").append(i).append("</span>\n");
				}
			}
		}
		// 显示下一页
		if (page < pageCount) {
			pages.append("<a class=\"next\" href=\"").append(buildPageHref(baseUrl, paramName, page + 1)).append("\">下一页</a>\n");
		} else {
			// 特定需求可隐藏
			pages.append("<a class=\"next\" href=\"javascript:;\" style=\"color:#ccc\">下一页</a>\n");
		}
		return pages.toString();
	}

	private static String buildPageHref(String baseUrl, String paramName, int targetPage) {
		String separator = baseUrl.contains("?") ? "&" : "?";
		return escapeHtmlAttribute(baseUrl + separator + paramName + "=" + targetPage);
	}

	private static String escapeHtmlAttribute(String value) {
		if (value == null || value.isEmpty()) {
			return "";
		}
		StringBuilder sb = new StringBuilder(value.length());
		for (int i = 0; i < value.length(); i++) {
			char c = value.charAt(i);
			switch (c) {
				case '&':
					sb.append("&amp;");
					break;
				case '"':
					sb.append("&quot;");
					break;
				case '\'':
					sb.append("&#39;");
					break;
				case '<':
					sb.append("&lt;");
					break;
				case '>':
					sb.append("&gt;");
					break;
				default:
					sb.append(c);
					break;
			}
		}
		return sb.toString();
	}

}
