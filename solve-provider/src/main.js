const { SerialPort } = require("serialport");
const { Buffer } = require("node:buffer");
const express = require("express");
const cubeSolver = require("cube-solver");

//U = R L F2 B2 R' L' D R L F2 B2 R' L'
//U' =R L F2 B2 R' L' D' R L F2 B2 R' L'
//U2 = R L F2 B2 R' L' D2 R L F2 B2 R' L'

console.log("Initializing solver");
cubeSolver.initialize("kociemba");
console.log("Done");

const scramble = cubeSolver.scramble();
console.log(scramble);

const buf = Buffer.alloc(1024);
let pos = 0;

const srPort = new SerialPort({
    path: "/dev/ttyACM0",
    baudRate: 115200,
    encoding: "utf-8",
});

srPort.on("open", () => {
    console.log("Connected");
    srPort.write("hello\n");
});

srPort.on("data", data => {
    pos += data.copy(buf, pos);
    if (buf.at(pos - 1) === 10) { // 10 == \n
        console.log("Arduino says:\n", buf.toString());
        buf.fill(0);
        pos = 0;
    }
});

srPort.on("error", (err) => {
    console.error("Serial error:", err.message);
});

// testing thing
const app = express();
const port = 3000;

app.get("/api", (req, res) => {
    res.json({ status: "ok", data: "Localhost API", solve: cubeSolver.solve(scramble, "kociemba")});
    console.log(req.query);
    srPort.write(req.query.balls + "\n");
});

const server = app.listen(port, () => {
    console.log("API running");
});