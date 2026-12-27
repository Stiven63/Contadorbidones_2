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
def escribir(i, texto): campo(i, texto.replace(" ", "%s"))
abrir()
campo(0, "25"); campo(1, "175"); campo(2, "80")
arriba(); tocar("Hombre"); tocar("4 a 5"); tocar("Definici"); foto("01_datos")
ver("Calcular mi plan"); tocar("Calcular mi plan"); foto("02_plan")
assert buscar("74.5 kg"), "el peso ideal no dio 74.5"
ver("2.340"); ver("16.380"); ver("70.200")
arriba(); tocar("Bajar peso meta", "content-desc"); assert buscar("74 kg"), "no bajo la meta"
tocar("Subir peso meta", "content-desc"); assert buscar("74.5 kg")
bajar(); foto("03_plan2"); ver("Usar este plan"); tocar("Usar este plan"); foto("04_permiso")
assert tocar("Allow", obligatorio=False), "no pidio permiso de notificaciones"
assert buscar("de 2340 kcal"), "no guardo el plan"; foto("05_inicio")
print("OK plan por peso ideal")
ver("Escribir"); tocar("Escribir"); foto("06_escribir"); tocar("a mano")
arriba(); tocar("Almuerzo")
campo(0, "Arroz"); campo(1, "200"); campo(2, "130"); foto("07_revisar")
ver("Guardar"); r = [n for n in nodos() if n.get("text") == "Guardar"]; adb("shell", "input", "tap", *centro(r[0])); time.sleep(3)
assert buscar("2080"), "no resto las calorias"
ver("Arroz, 260"); r = [n for n in nodos() if (n.get("text") or "").startswith("Arroz, ")]; adb("shell", "input", "tap", *centro(r[0])); time.sleep(2)
foto("08_comidas"); arriba(); assert buscar("1820"), "no repitio la comida"
ver("250 ml"); bajar(); tocar("250 ml"); tocar("500 ml"); assert buscar("0,75 L de 2,5 L"), "no sumo agua"
ver("Anotar 9 h"); tocar("Anotar 9 h"); assert buscar("Buen descanso"), "no anoto el sueño"; foto("09_agua_sueno")
arriba(); ver("Tus metas"); foto("09b_metas"); assert buscar("1 de 4"), "no conto la meta de dormir"
arriba(); tocar("Día anterior", "content-desc"); assert buscar("1800"), "se perdieron las comidas de la version anterior"
tocar("Día siguiente", "content-desc"); print("OK comidas, agua y no se pierde lo anterior")

ir("Quemar"); escribir(0, "jugue futbol 1 hora en cemento 5x5"); foto("10_frase")
assert buscar("Baby f") and buscar("624 kcal"), "no entendio el futbol"
tocar("Agregar"); assert buscar("624 kcal"), "no lo guardo"
escribir(0, "trote 25 minutos"); assert buscar("250 kcal"), "no entendio el trote"
tocar("Agregar"); assert buscar("874 kcal"), "no sumo solo"; foto("11_quemado")
ver("Rutinas guiadas"); bajar(); foto("12_lista"); ver("Futbolito 7x7"); tocar("Futbolito 7x7"); tocar("2 h"); foto("13_ejercicio"); assert buscar("1120 kcal")
adb("shell", "input", "keyevent", "KEYCODE_BACK"); time.sleep(2)
ver("Cuerpo completo"); tocar("Cuerpo completo"); r = [n for n in nodos() if n.get("text") == "1"]; adb("shell", "input", "tap", *centro(r[0])); time.sleep(1); foto("14_rutina"); assert buscar("Descansa"), "no conto el descanso"
ver("Terminar y guardar"); tocar("Terminar y guardar"); print("OK ejercicio escrito, lista y rutina")

ir("Progreso"); foto("15_progreso"); ver("Anotar mi peso"); tocar("Anotar mi peso"); campo(0, "79"); foto("16_pesarse"); tocar("Guardar y ajustar")
arriba(); assert buscar("79 kg") and buscar("Te faltan 4.5"), "no actualizo el peso"; foto("17_peso")
ver("Lo que quemaste"); foto("18_graficos"); ver("Lo que dormiste"); foto("18b_sueno"); ver("Bien regado"); foto("19_logros"); print("OK peso y progreso")
arriba(); tocar("Mes"); bajar(); foto("20_mes")
ir("Plan"); foto("21_plan"); assert not buscar("2.340"), "el plan no se ajusto con el peso nuevo"
ver("Agua, calor"); tocar("Agua, calor"); foto("21b_metas"); tocar("3 L"); arriba(); assert buscar("3 L"), "no cambio el agua"
ver("Poner alarma a las 08:00"); foto("21c_metas"); tocar("Poner alarma"); time.sleep(4); foto("21d_alarma")
abrir(); ver("Poner alarma"); adb("shell", "input", "keyevent", "KEYCODE_BACK"); time.sleep(2)
ver("Recordatorios"); tocar("Recordatorios"); foto("22_avisos")
adb("root"); time.sleep(4); adb("wait-for-device")
alarmas = adb("shell", "dumpsys", "alarm").count("contadorcalorias/.AvisoReceiver"); print("alarmas", alarmas); assert alarmas >= 10, "no programo las alarmas"
for c in ("Desayuno", "Almuerzo", "agua", "mover", "Once", "resumen", "peso", "dormir", "despertar"):
    adb("shell", "am", "broadcast", "-n", PK + "/.AvisoReceiver", "--es", "clave", c)
time.sleep(3); n = adb("shell", "dumpsys", "notification", "--noredact")
for t, debe in (("Buenos d", 1), ("A dormir", 1), ("0,75 L de 3 L", 1), ("Qué desayunaste", 1), ("Hora de almorzar", 0), ("Un vasito de agua", 1), ("Te moviste hoy", 0), ("Lunes de balanza", 1), ("Así fue tu d", 1)):
    print("  aviso", t, t in n); assert (t in n) == bool(debe), "aviso mal: " + t
adb("shell", "cmd", "statusbar", "expand-notifications"); time.sleep(3); foto("23_notificaciones")
adb("shell", "cmd", "statusbar", "collapse"); time.sleep(2); print("OK notificaciones")

adb("shell", "input", "keyevent", "KEYCODE_BACK"); time.sleep(2)
tocar("Sacar foto", "content-desc"); assert buscar("API key"), "no pidio la key"
campo(0, "clavefalsa"); ver("Guardar"); tocar("Guardar")
tocar("Sacar foto", "content-desc"); time.sleep(6)
for _ in range(6):
    if not any(tocar(t, obligatorio=False) for t in ("While using the app", "ALLOW", "Allow", "NEXT", "Next", "OK")): break
tocar("shutter", "resource-id", False); time.sleep(6)
tocar("done", "resource-id", False); time.sleep(8)
bajar(); r = espera("Gemini rechaz", 60)
print("OK camara + envio a Gemini" if r else "REVISAR: no llego la respuesta de Gemini")
ver("puedo comer"); tocar("puedo comer"); tocar("Dame ideas"); assert espera("Gemini rechaz", 40), "ideas no aviso el error"; foto("24_ideas")
adb("shell", "input", "keyevent", "KEYCODE_BACK"); time.sleep(2)
adb("shell", "am", "force-stop", PK); abrir(); assert buscar("520"), "se borro al cerrar"
ver("Borrar Arroz", "content-desc"); tocar("Borrar Arroz", "content-desc"); arriba(); assert buscar("260"), "no borro"
print("OK reabrir y borrar")
# semanas de peso inventadas, para ver el grafico y el aviso de bajar muy rapido
adb("shell", "am", "force-stop", PK); time.sleep(1)
d = datetime.date.fromisoformat(hoy)
for dias, kilos in ((35, 82.4), (28, 81.9), (21, 81.0), (14, 80.6), (7, 80.1)):
    print(adb("shell", f"sqlite3 /data/data/{PK}/databases/calorias.db \"INSERT OR REPLACE INTO peso VALUES ('{d - datetime.timedelta(dias)}', {kilos})\""))
abrir(); ir("Progreso"); foto("25_grafico_peso"); assert buscar("82.4 kg"), "no salio el grafico"
print("OK grafico de peso")
ir("Hoy"); adb("shell", "input", "keyevent", "KEYCODE_HOME"); time.sleep(2)
adb("shell", "settings", "put", "global", "auto_time", "0"); adb("shell", "date $(date -d '+1 day' +%m%d%H%M%Y.%S)"); time.sleep(3)
print(adb("shell", "date")); abrir(); foto("26_otro_dia"); assert buscar("Hoy") and not buscar("Ayer") and buscar("2320"), "no paso al dia nuevo"
print("OK cambio de dia")
log = adb("logcat", "-d", "-s", "AndroidRuntime:E"); print(log[-3000:])
assert "FATAL" not in log or PK not in log, "la app se cayo"
