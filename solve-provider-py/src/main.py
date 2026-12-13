import threading

from flask import Flask, request, redirect, url_for

import rubiks
import messaging as msg

# message consumer for serial communication
def consume_message(code: str | None, message: str):
    print(f"Arduino says:\n{message}")
    if code == msg.MSG_KIND_SCAN:
        send_solve_for(message)

def send_solve_for(cube: str) -> str | None:
    return send_solve(rubiks.solve(cube))

def send_solve(solve: str) -> str | None:
    if "Error" in solve:
        msg.send_rubiks("")
        return None
    transformed = rubiks.canonize(solve)
    msg.send_rubiks(transformed)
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
    transformed = rubiks.canonize(solve)
    
    html = "Solved:" + "<br>"
    html += solve + "<br>"
    html += "Length: " + str(solve.count(" ")) + "<br>"
    html += transformed + "<br>"
    html += "Length: " + str(transformed.count(" ") + 1) + "<br>"
    return html

@app.get("/scan")
def scan():
    msg.send_scan()
    return "sent scan signal"

@app.get("/shuffle")
def shuffle():
    moves = rubiks.random_moves()
    return redirect(url_for("send_moves", moves=moves))

@app.get("/moves")
def send_moves():
    moves = request.args.get("moves", None)
    if moves is None:
        return "Bad request"
    msg.send_rubiks(moves)
    return f"sent {moves}"

TEST_SHUFFLE = "F R L B' D R2 F R L F' B2"
@app.get("/a_shuffle")
def a_shuffle():
    moves = TEST_SHUFFLE
    return redirect(url_for("send_moves", moves=moves))

@app.get("/anti_a_shuffle")
def anti_a_shuffle():
    moves = rubiks.invert_moves(TEST_SHUFFLE)
    return redirect(url_for("send_moves", moves=moves))

@app.get("/")
def index():
    # predefined example inputs for the solver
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

if __name__ == "__main__":
    threading.Thread(target=msg.listen(consume_message), daemon=True).start()
    app.run(host="localhost", port=app_port)
