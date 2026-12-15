import java.nio.file.Path;
import java.sql.*;
import java.util.StringJoiner;
import util.DBConnection;

/** 로컬 실행기 전용 (WAR에 포함되지 않음). 원격 DB에는 스키마 조회만 실행한다. */
class InitPreviewArchive {
    public static void main(String[] args) throws Exception {
        Path path = Path.of(args[0]).toAbsolutePath();
        if (path.toString().contains(";")) throw new IllegalArgumentException("Invalid file path");
        String pw = System.getenv("LAW_PREVIEW_ARCHIVE_PASSWORD");
        if (pw == null || pw.isBlank()) throw new IllegalStateException("Missing archive key");
        StringJoiner columns = new StringJoiner(",");
        try (Connection source = DBConnection.getConnection(); Statement st = source.createStatement()) {
            try (ResultSet r = st.executeQuery("SELECT @@session.tx_read_only")) {
                if (!r.next() || r.getInt(1) != 1) throw new SQLException("Source session must be read-only");
            }
            try (ResultSet r = st.executeQuery("SELECT column_name, data_type FROM information_schema.columns "
                    + "WHERE table_schema=DATABASE() AND table_name='inquiries' ORDER BY ordinal_position")) {
                while (r.next()) {
                    String name = r.getString(1);
                    if (!name.matches("[a-z][a-z0-9_]*")) throw new SQLException("Unsupported source column");
                    String type = switch (r.getString(2).toLowerCase(java.util.Locale.ROOT)) {
                        case "varchar", "char", "text", "longtext", "mediumtext", "tinytext" -> "VARCHAR";
                        case "bigint", "smallint", "int", "mediumint", "tinyint" -> "BIGINT";
                        case "timestamp", "datetime" -> "TIMESTAMP(6)";
                        default -> throw new SQLException("Unsupported source type: " + name);
                    };
                    columns.add(name + " " + type);
                }
            }
        }
        try (Connection local = DriverManager.getConnection("jdbc:h2:file:" + path + ";CIPHER=AES;TRACE_LEVEL_FILE=0", "sa", pw + " " + pw);
             Statement st = local.createStatement()) {
            st.executeUpdate("CREATE TABLE IF NOT EXISTS inquiries_his (" + columns + ", deleted_by VARCHAR(191) NOT NULL, deleted_at TIMESTAMP NOT NULL, PRIMARY KEY(id))");
            st.executeUpdate("CREATE INDEX IF NOT EXISTS his_company_time ON inquiries_his(company_id,deleted_at)");
        }
        System.out.println("Source is read-only. Local encrypted archive is ready.");
    }
}
