# Rubik's cube solving robot
This is the codebase for our Rubik's cube solving robot. The robot uses a color sensor and 5 stepper motors to scan a cube and perform the necessary moves to solve it.  

The codebase consists of C++ code for the robot's microcontroller and Python code which is used to control the microcontroller via serial port. The Python code runs the solving algorithm and communicates its results to the microcontroller; this avoids memory constraints on the microcontroller.

The Scala and Nodejs parts of the codebase are obsolete and unused.

## Limitations
The project is complete save for the scanning feature which is currently unable to reliably distinguish colors.

---

# Rubikin kuution ratkaisu -robotti
Lähdekoodi robotillemme, joka ratkaisee Rubikin kuution. Robotti käyttää värisensoria ja viittä stepper moottoria kuution skannaukseen ja fyysiseen ratkaisemiseen.

Koodikanta koostuu mikrokontrollerin C++ koodista ja Python koodista, jolla ohjataan mikrokontrollerin toimintaa. Python koodi pyörittää ratkaisualgoritmia ja lähettää sen tulokset mikrokontrollerin hyödynnettäväksi. Ratkaisualgoritmi ei ole mikrokontrollerilla, koska siitä loppuu helposti muisti.

Koodikantaan kuuluu myös Scala ja Nodejs osat, jotka ovat tarpeettomia ja lopullisessa projektissa käyttämättömiä.

## Rajoitteet
Projekti on valmis skannaustoimintoa lukuun ottamatta, joka ei pysty kategorisoimaan sensorin lukemia väreihin luotettavasti.