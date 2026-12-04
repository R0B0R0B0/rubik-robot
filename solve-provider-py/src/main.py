import threading

import serial
from flask import Flask, request
import twophase.solver as sv

#cubestring = 'DUUBULDBFRBFRRULLLBRDFFFBLURDBFDFDRFRULBLUFDURRBLBDUDL'
#print(sv.solve(cubestring, 0, 10))

END = "$"

U = "R L F2 B2 R' L' D R L F2 B2 R' L'"
U_prime = "R L F2 B2 R' L' D' R L F2 B2 R' L'"
U2 = "R L F2 B2 R' L' D2 R L F2 B2 R' L'"

sr_port = serial.Serial("/dev/ttyACM0", 115200, timeout=5)
print("Serial connected")
sr_port.write(f"wassup{END}".encode())

sr_lock = threading.Lock()

def read_serial():
    while True:
        if bites := sr_port.read_until(END):
            msg = bites.decode("utf-8")
            print(f"Arduino says:\n{msg}")

app = Flask(__name__)

@app.get("/api")
def api():
    #return request.args.get("balls")
    cube = request.args.get("cube", None)
    if cube == None:
        return "Bad request"
    solve = sv.solve(cube, 19, 2)
    transformed = transform_solution(solve)
    with sr_lock:
        sr_port.write(f"{transformed}{END}".encode("utf-8"))
    
    html = "Solved:" + "<br>"
    html += solve + "<br>"
    html += "Length: " + str(solve.count(" ")) + "<br>"
    html += transformed + "<br>"
    html += "Length: " + str(transformed.count(" ") + 1) + "<br>"
    return html

def transform_solution(solution):
    parenth = solution.index("(")
    solution = solution[:parenth-1]
    solution = solution.replace("3", "'")
    solution = solution.replace("U'", U_prime)
    solution = solution.replace("U2", U2)
    solution = solution.replace("U", U)
    return solution

if __name__ == "__main__":
    threading.Thread(target=read_serial, daemon=True).start()
    app.run(host="localhost", port=3000)
