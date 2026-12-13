import serial
import serial.tools.list_ports

def find_arduino_port():
    for port in serial.tools.list_ports.comports():
        if ("Arduino" in port.description or 
            "CH340" in port.description or
            (port.manufacturer and "Arduino" in port.manufacturer)):
            return port.device
    return None

def find_esp_port():
    for port in serial.tools.list_ports.comports():
        if ("Arduino" in port.description or 
            "CP2102" in port.description or
            (port.manufacturer and "Silicon Labs" in port.manufacturer)):
            return port.device
    return None

def open_serial():
    """
    Tries to find a port connected to esp32 or Arduino and opens a pyserial port on it.  
    Exits the program if port not found (the microcontroller is an essential part of the program)
    """
    port = find_esp_port() or find_arduino_port()

    if not port:
        print("Microcontroller port not found")
        exit()

    return serial.Serial(port, 115200, timeout=None)