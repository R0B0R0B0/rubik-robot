import threading

import serial
import serial.tools.list_ports
from flask import Flask, request
import twophase.solver as sv

#cubestring = 'DUUBULDBFRBFRRULLLBRDFFFBLURDBFDFDRFRULBLUFDURRBLBDUDL'
#print(sv.solve(cubestring, 0, 10))

MSG_START = b"<"
MSG_END = b">"

U = "R L F2 B2 R' L' D R L F2 B2 R' L'"
U_prime = "R L F2 B2 R' L' D' R L F2 B2 R' L'"
U2 = "R L F2 B2 R' L' D2 R L F2 B2 R' L'"

def find_arduino_port():
    for port in serial.tools.list_ports.comports():
        if ("Arduino" in port.description or 
            "CH340" in port.description or
            (port.manufacturer and "Arduino" in port.manufacturer)):
            return port.device
    return None

arduino_port = find_arduino_port()
if not arduino_port:
    print("Arduino not found")
    exit()

sr_port = serial.Serial(arduino_port, 115200, timeout=None)
print("Serial connected")
#sr_port.write(f"{MSG_START}wassup{MSG_END}".encode())

sr_lock = threading.Lock()

message_buffer = bytearray()
msg_open = False

def read_messages():
    global message_buffer, msg_open

    messages = []

    for byte in sr_port.read():
        if byte == MSG_START[0]:
            message_buffer.clear()
            msg_open = True
        elif byte == MSG_END[0]:
            if msg_open:
                messages.append(message_buffer.decode(errors="replace"))
            message_buffer.clear()
            msg_open = False
        else:
            message_buffer.append(byte)

    return messages

def print_serial():
    while True:
        try:
            for message in read_messages():
                print(f"Arduino says:\n{message}")
        except Exception as e:
            print(e) # schlorp up errors (non-silently) cuz we don't care here

app = Flask(__name__)

@app.get("/api")
def api():
    #return request.args.get("balls")
    cube = request.args.get("cube", None)
    if cube == None:
        return "Bad request"
    solve = sv.solve(cube, 19, 2)
    if "Error" in solve:
        with sr_lock:
            sr_port.write(MSG_START + b"1" + MSG_END)
        return "No solve"
    transformed = transform_solution(solve)
    with sr_lock:
        sr_port.write(MSG_START + b"1" + transformed.encode() + MSG_END)
    
    html = "Solved:" + "<br>"
    html += solve + "<br>"
    html += "Length: " + str(solve.count(" ")) + "<br>"
    html += transformed + "<br>"
    html += "Length: " + str(transformed.count(" ") + 1) + "<br>"
    return html

def transform_solution(solution: str):
    parenth = solution.index("(")
    solution = solution[:parenth-1]
    solution = solution.replace("1", "")
    solution = solution.replace("3", "'")
    solution = solution.replace("U'", U_prime)
    solution = solution.replace("U2", U2)
    solution = solution.replace("U", U)
    return solution

if __name__ == "__main__":
    threading.Thread(target=print_serial, daemon=True).start()
    app.run(host="localhost", port=3000)
