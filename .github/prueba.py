# abre la app en el emulador, la usa y saca capturas
import re, subprocess, time, os, xml.etree.ElementTree as ET
os.makedirs("capturas", exist_ok=True)
PK = "com.sox.contadorcalorias"
def adb(*a): return subprocess.run(["adb", *a], capture_output=True, text=True).stdout
def nodos():
    for _ in range(5):
        adb("shell", "uiautomator", "dump", "/sdcard/v.xml")
        t = adb("shell", "cat", "/sdcard/v.xml")
        if t.startswith("<?xml"): return list(ET.fromstring(t).iter("node"))
        time.sleep(2)
    return []
def centro(n):
    a = list(map(int, re.findall(r"\d+", n.get("bounds"))))
    return str((a[0]+a[2])//2), str((a[1]+a[3])//2)
def buscar(x, attr="text"): return [n for n in nodos() if x in (n.get(attr) or "")]
def cerrar_teclado():
    if "mInputShown=true" in adb("shell", "dumpsys", "input_method"):
        adb("shell", "input", "keyevent", "KEYCODE_BACK"); time.sleep(1)
def bajar(): adb("shell", "input", "swipe", "500", "1700", "500", "700", "600"); time.sleep(1)
def tocar(x, attr="text", obligatorio=True):
    r = buscar(x, attr)
    if not r:
        if obligatorio: foto("error"); raise SystemExit("no encontre: " + x)
        return False
    adb("shell", "input", "tap", *centro(r[-1])); time.sleep(2); return True
def foto(n):
    with open(f"capturas/{n}.png", "wb") as f: f.write(subprocess.run(["adb","exec-out","screencap","-p"],capture_output=True).stdout)
def campo(i, valor):
    e = [n for n in nodos() if n.get("class") == "android.widget.EditText"]
    adb("shell", "input", "tap", *centro(e[i])); time.sleep(1)
    adb("shell", "input", "keyevent", "KEYCODE_MOVE_END")
    for _ in range(4): adb("shell", "input", "keyevent", "KEYCODE_DEL")
    adb("shell", "input", "text", valor); time.sleep(1); cerrar_teclado()
def espera(x, seg):
    for _ in range(seg // 3):
        if buscar(x): return True
        time.sleep(3)
    return False
def ver(x, attr="text", veces=6):
    # busca bajando por la pantalla
    for _ in range(veces):
        r = [n for n in buscar(x, attr) if n.get("bounds") != "[0,0][0,0]"]
        if r: return r
        bajar()
    foto("error"); raise SystemExit("no encontre: " + x)
def arriba():
    for _ in range(4): adb("shell", "input", "swipe", "500", "800", "500", "1900", "200")
    time.sleep(1)
def ir(x):
    r = [n for n in nodos() if n.get("text") == x]
    adb("shell", "input", "tap", *centro(max(r, key=lambda n: int(centro(n)[1])))); time.sleep(2)
def abrir(): adb("shell", "am", "start", "-W", "-n", PK + "/.MainActivity"); time.sleep(5)

import sqlite3, datetime
adb("install", "-r", "app/build/outputs/apk/debug/app-debug.apk")
# deja una base como la de la version anterior, para ver que no se pierdan las comidas
hoy = adb("shell", "date", "+%Y-%m-%d").strip(); ayer = str(datetime.date.fromisoformat(hoy) - datetime.timedelta(1))
b = sqlite3.connect("vieja.db")
b.execute("CREATE TABLE comida (id INTEGER PRIMARY KEY AUTOINCREMENT, fecha TEXT NOT NULL, nombre TEXT NOT NULL, gramos REAL NOT NULL, calorias100 REAL NOT NULL, proteinas100 REAL NOT NULL, carbos100 REAL NOT NULL, grasas100 REAL NOT NULL)")
b.execute("INSERT INTO comida VALUES (NULL, ?, 'Cazuela antigua', 1000, 180, 9, 20, 6)", (ayer,))
b.execute("PRAGMA user_version = 1"); b.commit(); b.close()
adb("push", "vieja.db", "/data/local/tmp/vieja.db"); adb("shell", "chmod", "644", "/data/local/tmp/vieja.db")
adb("shell", f"run-as {PK} mkdir -p databases"); adb("shell", f"run-as {PK} cp /data/local/tmp/vieja.db databases/calorias.db")
adb("logcat", "-c")
abrir()
campo(0, "25"); campo(1, "175"); campo(2, "80")
arriba(); tocar("Hombre"); foto("0_datos"); tocar("4 a 5"); tocar("Definici")
ver("Cuello"); e = len([n for n in nodos() if n.get("class") == "android.widget.EditText"])
campo(e - 2, "90"); campo(e - 1, "38"); ver("Calcular mi plan"); foto("0b_medidas")
tocar("Calcular mi plan"); foto("0c_plan")
ver("2340 kcal"); ver("75 kg"); ver("Usar este plan"); tocar("Usar este plan")
assert buscar("de 2340 kcal"), "no guardo el plan"
foto("1_inicio")
ver("A mano"); tocar("A mano"); campo(0, "Arroz"); campo(1, "200"); campo(2, "130"); foto("2_revisar")
ver("Guardar"); r = [n for n in nodos() if n.get("text") == "Guardar"]; adb("shell", "input", "tap", *centro(r[0])); time.sleep(3)
assert buscar("2080"), "no resto las calorias"; foto("3_guardado")
bajar(); foto("3b_lista"); ver("Arroz")
adb("shell", "am", "force-stop", PK); abrir(); assert buscar("2080"), "se borro al cerrar"
print("OK perfil, plan, comida a mano y reabrir")
tocar("Día anterior", "content-desc"); assert buscar("1800"), "se perdieron las comidas de la version anterior"; foto("3c_ayer")
tocar("Día siguiente", "content-desc"); print("OK no se pierden las comidas al actualizar")
ir("Quemar"); foto("8_quemar"); ver("Trotar"); foto("8b_ejercicios"); ver("Pichanga"); tocar("Pichanga"); assert buscar("280 kcal"), "pichanga no dio 280"; foto("8c_registrar")
tocar("Guardar ejercicio"); arriba(); assert buscar("280 kcal"), "no guardo el ejercicio"; foto("8d_guardado")
ver("Lo que gasta tu cuerpo"); bajar(); foto("8e_gasto"); bajar(); foto("8f_oms")
print("OK ejercicio")
ir("Semana"); assert buscar("280") and buscar("1030"), "la semana no cuadra"; foto("9_semana"); bajar(); foto("9b_semana"); ver("60 de 150")
print("OK semana")
ir("Perfil"); foto("10_perfil"); ver("Ajustes"); foto("10b_perfil")
tocar("Sacar foto", "content-desc"); assert buscar("API key"), "no pidio la key"
campo(0, "clavefalsa"); foto("4_ajustes"); ver("Guardar"); tocar("Guardar")
tocar("Sacar foto", "content-desc"); time.sleep(6)
for _ in range(6):
    if not any(tocar(t, obligatorio=False) for t in ("While using the app", "ALLOW", "Allow", "NEXT", "Next", "OK")): break
tocar("shutter", "resource-id", False); time.sleep(6)
tocar("done", "resource-id", False); time.sleep(8)
bajar(); r = espera("Gemini rechaz", 60); foto("7_error_key")
print("OK camara + envio a Gemini" if r else "REVISAR: no llego la respuesta de Gemini")
ver("Borrar Arroz", "content-desc"); tocar("Borrar Arroz", "content-desc"); assert not buscar("Arroz"), "no borro"
ir("Quemar"); ver("Borrar Pichanga", "content-desc"); tocar("Borrar Pichanga", "content-desc"); assert not buscar("Borrar Pichanga", "content-desc"), "no borro ejercicio"
print("OK borrar")
adb("shell", "input", "keyevent", "KEYCODE_HOME"); time.sleep(2); adb("shell", "input", "swipe", "500", "1900", "500", "500", "200"); time.sleep(3); foto("11_logo")
log = adb("logcat", "-d", "-s", "AndroidRuntime:E"); print(log[-3000:])
assert "FATAL" not in log or PK not in log, "la app se cayo"
