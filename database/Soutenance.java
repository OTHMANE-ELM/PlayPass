import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/** Programme autonome à lancer depuis la racine du projet. */
public class Soutenance {
    public static void main(String[] args) throws Exception {
        var maintenant = LocalDateTime.now(ZoneId.of("Africa/Casablanca")).withNano(0);
        var base = "playpass_demo_" + maintenant.format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
            + "_" + UUID.randomUUID().toString().substring(0,6);
        var env = System.getenv();
        var commande = new ProcessBuilder(env.getOrDefault("MYSQL_EXE","C:/xampp/mysql/bin/mysql.exe"),
            "--no-defaults","--host=localhost","--port="+env.getOrDefault("DB_PORT","3306"),
            "--user="+env.getOrDefault("DB_USERNAME","root"),"--default-character-set=utf8mb4","--batch");
        commande.environment().put("MYSQL_PWD",env.getOrDefault("DB_PASSWORD",""));
        var sql = new StringBuilder();
        for (var fichier : new String[]{"init.sql","02_reservations.sql","03_parties.sql","04_prolongations.sql",
                                       "06_encaissements.sql","demo.sql"}) {
            var script = Files.readString(Path.of("database",fichier));
            sql.append(script.replace("CREATE DATABASE IF NOT EXISTS","CREATE DATABASE")
                .replace("playpass_db",base)).append('\n');
        }
        sql.append("SET @t=CAST('").append(maintenant.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")))
            .append("' AS DATETIME);\n").append(Files.readString(Path.of("database","soutenance.sql.txt")));
        var client = commande.redirectError(ProcessBuilder.Redirect.INHERIT)
            .redirectOutput(ProcessBuilder.Redirect.INHERIT).start();
        try (var sortie = client.outputWriter(StandardCharsets.UTF_8)) {
            sortie.write(sql.toString());
        }
        if (client.waitFor()!=0) throw new IOException("Échec de la préparation de la base de démonstration.");
        System.out.println("Casablanca " + maintenant);
        System.out.println("$env:DB_NAME=\"" + base + "\"");
    }
}
