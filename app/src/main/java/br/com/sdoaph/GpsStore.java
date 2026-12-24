package br.com.sdoaph;

import android.content.Context;
import java.io.*;
import java.nio.charset.StandardCharsets;
import org.json.JSONArray;
import org.json.JSONObject;

/** Pontos de GPS cifrados, um por linha ("horario|cifrado"), um arquivo por ocorrência. */
final class GpsStore {
  static boolean valid(String id) { return id != null && id.matches("[A-Za-z0-9-]{1,64}"); }

  private static File file(Context c, String id) { return new File(c.getFilesDir(), "gps_" + id + ".log"); }

  static synchronized void append(Context c, String id, long time, JSONObject point) throws Exception {
    try (FileOutputStream out = new FileOutputStream(file(c, id), true)) {
      out.write((time + "|" + Crypto.encrypt(point.toString()) + "\n").getBytes(StandardCharsets.UTF_8));
    }
  }

  static synchronized String read(Context c, String id, long since) {
    JSONArray a = new JSONArray();
    try (BufferedReader in = new BufferedReader(new FileReader(file(c, id)))) {
      String line;
      while ((line = in.readLine()) != null) {
        try {
          int p = line.indexOf('|');
          if (Long.parseLong(line.substring(0, p)) > since) a.put(new JSONObject(Crypto.decrypt(line.substring(p + 1))));
        } catch (Exception ignored) {}
      }
    } catch (IOException ignored) {}
    return a.toString();
  }

  static synchronized void delete(Context c, String id) { file(c, id).delete(); }

  /** Apaga trajetos de outras ocorrências e o armazenamento antigo sem criptografia. */
  static synchronized void deleteOthers(Context c, String keep) {
    File[] files = c.getFilesDir().listFiles();
    if (files != null) for (File f : files)
      if (f.getName().startsWith("gps_") && !f.equals(file(c, keep))) f.delete();
    c.getSharedPreferences("sdo_gps", Context.MODE_PRIVATE).edit().clear().commit();
  }
}
