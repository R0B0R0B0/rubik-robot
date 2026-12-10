import threading
import random

import serial
import serial.tools.list_ports
from flask import Flask, request, redirect, url_for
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
            "CP2102" in port.description or
            (port.manufacturer and "Silicon Labs" in port.manufacturer)):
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
        elif msg_open:
            message_buffer.append(byte)

    return messages

def listen_serial():
    while True:
        try:
            for message in read_messages():
                consume_message(message)
        except Exception as e:
            print("Python error: ")
            print(e) # schlorp up errors (non-silently) cuz we don't care here

def consume_message(message):
    print(f"Arduino says:\n{message}")
    if len(message) > 0 and message[0] == "2":
        send_solve_for(message[1:])

def send_solve_for(cube):
    #solve = sv.solve(cube, 19, 2)
    return send_solve(sv.solve(cube, 0, 2))

def send_solve(solve):
    if "Error" in solve:
        with sr_lock:
            sr_port.write(MSG_START + b"1" + MSG_END) # 1 = rubiks str
        return None
    transformed = transform_solution(solve)
    with sr_lock:
        sr_port.write(MSG_START + b"1" + transformed.encode() + MSG_END)
    return solve

app = Flask(__name__)
app_port = 3000

@app.get("/solve")
def solve_page():
    cube = request.args.get("cube", None)
    if cube == None:
        return "Bad request"
    solve = send_solve_for(cube)
    if solve is None:
        return "No solve"
    transformed = transform_solution(solve)
    
    html = "Solved:" + "<br>"
    html += solve + "<br>"
    html += "Length: " + str(solve.count(" ")) + "<br>"
    html += transformed + "<br>"
    html += "Length: " + str(transformed.count(" ") + 1) + "<br>"
    return html

@app.get("/scan")
def scan():
    with sr_lock:
        sr_port.write(MSG_START + b"2" + MSG_END)
    return "sent scan signal"

@app.get("/shuffle")
def shuffle():
    moves = random_moves()
    return redirect(url_for("send_moves", moves=moves))
    #return send_moves()

@app.get("/moves")
def send_moves():
    moves = request.args.get("moves", None)
    if moves is None:
        return "Bad request"
    with sr_lock:
        sr_port.write(MSG_START + b"1" + moves.encode() + MSG_END)
    return f"sent {moves}"

TEST_SHUFFLE = "F R L B' D R2 F R L F' B2"
@app.get("/a_shuffle")
def a_shuffle():
    moves = TEST_SHUFFLE
    return redirect(url_for("send_moves", moves=moves))

@app.get("/anti_a_shuffle")
def anti_a_shuffle():
    moves = invert_moves(TEST_SHUFFLE)
    return redirect(url_for("send_moves", moves=moves))


@app.get("/")
def index():
    ex = {
        "U": "UUUUUUUUUBBBRRRRRRRRRFFFFFFDDDDDDDDDFFFLLLLLLLLLBBBBBB",
        "R": "UUFUUFUUFRRRRRRRRRFFDFFDFFDDDBDDBDDBLLLLLLLLLUBBUBBUBB",
        "F": "UUUUUULLLURRURRURRFFFFFFFFFRRRDDDDDDLLDLLDLLDBBBBBBBBB",
        "D": "UUUUUUUUURRRRRRFFFFFFFFFLLLDDDDDDDDDLLLLLLBBBBBBBBBRRR",
        "L": "BUUBUUBUURRRRRRRRRUFFUFFUFFFDDFDDFDDLLLLLLLLLBBDBBDBBD",
        "B": "RRRUUUUUURRDRRDRRDFFFFFFFFFDDDDDDLLLULLULLULLBBBBBBBBB",
        "19":"DUUBULDBFRBFRRULLLBRDFFFBLURDBFDFDRFRULBLUFDURRBLBDUDL",
        "a_shuffle_starting_pos_ratkaisu" : "DBDBUFBUURLLURUBRLDFFUFBDBUFLRDDDULFLDRFLLBFRBRFRBRUDL",
        "eras_ratkaisu" : "UFDUUUDBFDFLRLDRURRLLFBBLDBURUFDBUUFRRBLRDBLFBRFBFDDLL"
    }
    html = ""
    for key in ex.keys():
        html += f'<a href="{url_for("solve_page", cube=ex[key])}">Solve {key}</a><br>'
    html += f'<a href="{url_for("shuffle")}">Shuffle</a><br>'
    html += f'<a href="{url_for("scan")}">Scan</a><br>'
    html += f'<a href="{url_for("a_shuffle")}">A shuffle</a><br>'
    html += f'<a href="{url_for("anti_a_shuffle")}">Anti A shuffle</a><br>'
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

def random_moves():
    moves = []
    prev_side = None
    for _ in range(25):
        while (side := "RFDLB"[random.randrange(5)]) == prev_side:
            pass
        modifier = ["", "", "", "'", "2"][random.randrange(5)]
        moves.append(side + modifier)
        prev_side = side
    return " ".join(moves)

def invert_moves(moves_str):
    moves = moves_str.split(" ")
    inverted = [invert_single_move(move) for move in reversed(moves)]
    return inverted

def invert_single_move(move):
    if len(move) == 2:
        if move[1] == "2":
            return move
        elif move[1] == "'":
            return move[0]
    return move + "'"

if __name__ == "__main__":
    threading.Thread(target=listen_serial, daemon=True).start()
    app.run(host="localhost", port=app_port)
