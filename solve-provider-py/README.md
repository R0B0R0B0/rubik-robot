# Python communication & solver
This is a simple python server used to communicate with the microcontroller both ways via serial port. It hosts a web page on localhost:3000 and exposes useful controls on different paths.  
This also hosts the rubik's cube solver used by the robot (not on the microcontroller due to memory constraints)

## Setup
```
python -m venv env  
(linux) source ./env/bin/activate[.csh|.fish]  
(windows) ./env/Scripts/activate  
pip install -r requirements.txt  
```
Deactivate the virtual environment with `deactivate`.  
Serve with `python src/main.py`. The virtual environment needs to be active.  

Generating tables for the solving algorithm incurs a ~1h first-setup time (varies)