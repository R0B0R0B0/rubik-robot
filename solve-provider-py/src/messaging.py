import threading
from collections.abc import Callable

from serial_helper import open_serial

sr_lock = threading.Lock()
consume_lock = threading.Lock()
sr_port = open_serial()
print("Serial connected")
#sr_port.write(f"{MSG_START}wassup{MSG_END}".encode())

MSG_START = b"<"
MSG_END = b">"
MSG_KIND_RUBIKS = "1"
MSG_KIND_SCAN = "2"

message_buffer = bytearray()
msg_open = False

def read_messages() -> list[str]:
    "Reads bytes from the serial port byte-by-byte, collecting messages wrapped in start and end markers and returns them"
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

def listen(consume_message: Callable[[str | None, str], None]) -> Callable:
    "Makes a serial listen thread target function that uses the given message consumer callback"
    def inner():
        while True:
            try:
                for message in read_messages():
                    with consume_lock:
                        code = None if len(message) == 0 else message[0]
                        consume_message(code, message)
            except Exception as e:
                print("Python error: ")
                print(e) # schlorp up errors (non-silently) cuz we don't care here (one failed communication shouldn't drop it completely)
    return inner

def send_rubiks(body: str):
    "Sends a string of rubik's cube moves to serial. Prepends the rubiks message kind."
    send(MSG_KIND_RUBIKS, body)

def send_scan():
    "Sends a scan signal to serial (an empty message with scan kind)"
    send(MSG_KIND_SCAN, "")

def send(code: str, body: str):
    """
    Sends a message to serial wrapped in message start and end markers. 
    `code` is a character specifying the kind of the message which is prepended to the message body.
    """
    with sr_lock:
        #print("write", MSG_START + code.encode() + body.encode() + MSG_END)
        sr_port.write(MSG_START + code.encode() + body.encode() + MSG_END)