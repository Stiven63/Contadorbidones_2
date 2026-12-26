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
adb("install", "-r", "app/build/outputs/apk/debug/app-debug.apk")
adb("logcat", "-c")
adb("shell", "am", "start", "-W", "-n", PK + "/.MainActivity"); time.sleep(5)
campo(0, "25"); campo(1, "175"); campo(2, "80")
tocar("Hombre"); tocar("4 a 5"); tocar("Definici"); foto("0_perfil")
bajar()
e = len([n for n in nodos() if n.get("class") == "android.widget.EditText"])
campo(e - 2, "90"); campo(e - 1, "38"); bajar(); foto("0b_medidas")
tocar("Calcular mi plan"); foto("0c_plan")
assert buscar("2340 kcal"), "el plan no dio 2340"
bajar(); tocar("Usar este plan")
assert buscar("Te quedan 2340"), "no guardo el plan"
foto("1_inicio")
tocar("A mano"); campo(0, "Arroz"); campo(1, "200"); campo(2, "130")
cerrar_teclado(); time.sleep(1)
foto("2_revisar")
if not buscar("Arroz"): raise SystemExit("se perdio la pantalla de revisar")
assert buscar("260 kcal"), "no calculo 260"
adb("shell", "input", "swipe", "500", "1500", "500", "300"); time.sleep(1)
r = [n for n in nodos() if n.get("text") == "Guardar"]; adb("shell", "input", "tap", *centro(r[0])); time.sleep(2)
assert buscar("260 kcal") and buscar("Arroz"), "no guardo"
foto("3_guardado")
adb("shell", "am", "force-stop", PK); adb("shell", "am", "start", "-W", "-n", PK + "/.MainActivity"); time.sleep(4)
assert buscar("Arroz"), "se borro al cerrar"
print("OK perfil y plan"); print("OK a mano, guardar y reabrir")
tocar("Sacar foto"); assert buscar("API key"), "no pidio la key"
campo(0, "clavefalsa"); campo(2, "2000"); cerrar_teclado(); foto("4_ajustes"); tocar("Guardar"); assert buscar("Meta del día: 2000"), "no guardo la meta"; foto("4b_meta")
tocar("Sacar foto"); time.sleep(6)
for _ in range(6):
    if not any(tocar(t, obligatorio=False) for t in ("While using the app", "ALLOW", "Allow", "NEXT", "Next", "OK")): break
foto("5_camara")
tocar("shutter", "resource-id", False); time.sleep(6); foto("6_foto_tomada")
tocar("done", "resource-id", False)
r = espera("Gemini rechaz", 60); foto("7_error_key")
print("OK camara + envio a Gemini" if r else "REVISAR: no llego la respuesta de Gemini")
tocar("Borrar"); assert not buscar("Arroz"), "no borro"
print("OK borrar")
log = adb("logcat", "-d", "-s", "AndroidRuntime:E"); print(log[-3000:])
assert "FATAL" not in log or PK not in log, "la app se cayo"
