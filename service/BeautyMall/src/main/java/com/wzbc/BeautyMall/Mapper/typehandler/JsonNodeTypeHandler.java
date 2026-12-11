package com.wzbc.BeautyMall.Mapper.typehandler;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.ibatis.type.BaseTypeHandler;
import org.apache.ibatis.type.JdbcType;
import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/** 将 MySQL JSON 列映射为 JSON 对象，避免接口返回转义后的 JSON 字符串。 */
public class JsonNodeTypeHandler extends BaseTypeHandler<JsonNode> {
    private static final ObjectMapper JSON = new ObjectMapper();
    @Override
    public void setNonNullParameter(PreparedStatement ps, int i, JsonNode value, JdbcType jdbcType) throws SQLException {
        ps.setString(i, value.toString());
    }
    @Override
    public JsonNode getNullableResult(ResultSet rs, String column) throws SQLException { return parse(rs.getString(column)); }
    @Override
    public JsonNode getNullableResult(ResultSet rs, int column) throws SQLException { return parse(rs.getString(column)); }
    @Override
    public JsonNode getNullableResult(CallableStatement cs, int column) throws SQLException { return parse(cs.getString(column)); }
    private JsonNode parse(String value) throws SQLException {
        if (value == null) return null;
        try { return JSON.readTree(value); }
        catch (JsonProcessingException e) { throw new SQLException("SKU规格JSON无效", e); }
    }
}
