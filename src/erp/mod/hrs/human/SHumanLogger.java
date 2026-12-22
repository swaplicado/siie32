/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package erp.mod.hrs.human;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 *
 * @author César Orozco
 */
public class SHumanLogger {

    private static final String LOG_FOLDER = "HumandLogs";

    /**
     * Abre (en modo append) el archivo de log del día dentro de LOG_FOLDER.
     */
    private static PrintWriter openWriter() throws IOException {
        File folder = new File(LOG_FOLDER);
        if (!folder.exists()) {
            folder.mkdirs();
        }
        String fileName = new SimpleDateFormat("yyyy-MM-dd").format(new Date()) + ".log";
        File file = new File(folder, fileName); // carpeta + archivo, con separador correcto
        return new PrintWriter(new FileWriter(file, true));
    }

    private static String now() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
    }

    public static synchronized void log(
            final SHumanAction action,
            final String employeeCode,
            final String json,
            final SHumanResponse response
    ) {
        try (PrintWriter writer = openWriter()) {
            writer.println("==================================================");
            writer.println("DATE: " + now());
            writer.println("ACTION: " + action);
            writer.println("EMPLOYEE: " + employeeCode);
            writer.println("STATUS: " + response.getStatusCode());
            writer.println("SUCCESS: " + response.isSuccess());

            writer.println("JSON SENT:");
            writer.println(json);

            writer.println("RESPONSE:");
            writer.println(response.getResponseBody());

            writer.println("ERROR:");
            writer.println(response.getError());

            writer.println("==================================================");
            writer.println();
        }
        catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static synchronized void logError(
            final Exception exception
    ) {
        try (PrintWriter writer = openWriter()) {
            writer.println("**************** ERROR ****************");
            writer.println("DATE: " + now());
            exception.printStackTrace(writer);
            writer.println("****************************************");
            writer.println();
        }
        catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static synchronized void logSkipped(
            final SHumanAction action,
            final int employeeId,
            final int departmentId,
            final String reason
    ) {
        try (PrintWriter writer = openWriter()) {
            writer.println("================ SKIPPED ================");
            writer.println("DATE: " + now());
            writer.println("ACTION: " + action);
            writer.println("EMPLOYEE ID: " + employeeId);
            writer.println("DEPARTMENT ID: " + departmentId);
            writer.println("REASON: " + reason);
            writer.println("=========================================");
            writer.println();
        }
        catch (Exception e) {
            e.printStackTrace();
        }
    }
}
