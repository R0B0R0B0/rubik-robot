//EI TARVITSE TIETÄÄ MITEN TOIMII


package rubik

import java.nio.file.{Files, Paths}

object HtmlVisualizer {

  def writeToFile(cube: RubiksCube, moves: List[Move], outputPath: String): Unit = {
    val movesJson = moves.map(m => s"${'"'}${m.name}${'"'}").mkString("[", ", ", "]")

    val html = template
      .replace("/*CUBE_DATA*/ []", cube.toJson)
      .replace("/*MOVES_DATA*/ []", movesJson)

    Files.write(Paths.get(outputPath), html.getBytes("UTF-8"))
    println(s"Visualisointi valmis: $outputPath")
  }

  private val template: String = """<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
    <title>3D Rubik Animator</title>
    <style>
        body { margin: 0; overflow: hidden; background-color: #0f0f0f; font-family: sans-serif; }

        /* Yläpaneeli */
        #control-panel {
            position: absolute; top: 15px; left: 50%; transform: translateX(-50%);
            background: rgba(30, 30, 30, 0.85); padding: 15px 25px; border-radius: 10px;
            box-shadow: 0 4px 15px rgba(0,0,0,0.5); text-align: center; z-index: 100;
            backdrop-filter: blur(5px); border: 1px solid rgba(255,255,255,0.1);
        }
        button {
            background: #2a6df4; color: white; border: none; padding: 10px 15px;
            margin: 5px; border-radius: 5px; cursor: pointer; font-weight: bold;
            transition: background 0.2s;
        }
        button:hover { background: #1b53c5; }
        button:disabled { background: #555; cursor: not-allowed; }
        #status { color: #aaa; margin-top: 10px; font-size: 13px; font-family: monospace; }
        #move-indicator { color: #fff; font-size: 18px; font-weight: bold; margin-bottom: 5px; }

        /* UUSI: Sivupaneeli siirtolistalle */
        #sidebar {
            position: absolute; top: 15px; left: 15px; bottom: 15px; width: 180px;
            background: rgba(30, 30, 30, 0.85); border-radius: 10px; padding: 15px;
            box-shadow: 0 4px 15px rgba(0,0,0,0.5); color: white; z-index: 100;
            backdrop-filter: blur(5px); border: 1px solid rgba(255,255,255,0.1);
            display: flex; flex-direction: column;
        }
        #sidebar-title {
            font-weight: bold; text-transform: uppercase; letter-spacing: 1px;
            font-size: 14px; margin-bottom: 12px; border-bottom: 1px solid rgba(255,255,255,0.2);
            padding-bottom: 8px; text-align: center; color: #2a6df4;
        }
        #moves-list-container {
            overflow-y: auto; flex-grow: 1; padding-right: 5px;
        }
        /* Yksittäinen siirto listassa */
        .move-item {
            padding: 8px; margin: 5px 0; border-radius: 5px;
            font-family: monospace; font-size: 16px; text-align: center;
            transition: all 0.2s; color: #888; border: 1px solid transparent;
        }
        /* Aktiivinen siirto loistaa sinisenä */
        .move-item.active {
            background: #2a6df4; color: white; font-weight: bold;
            transform: scale(1.03); box-shadow: 0 0 10px rgba(42, 109, 244, 0.4);
            border: 1px solid rgba(255,255,255,0.2);
        }
        /* Tehdyt siirto muuttuvat himmeiksi ja yliviivatuiksi */
        .move-item.done {
            color: #444; text-decoration: line-through;
        }
    </style>
    <script src="https://cdnjs.cloudflare.com/ajax/libs/three.js/r128/three.min.js"></script>
    <script src="https://cdn.jsdelivr.net/npm/three@0.128.0/examples/js/controls/OrbitControls.js"></script>
</head>
<body>
    <!-- Sivupaneeli siirtolistalle -->
    <div id="sidebar">
        <div id="sidebar-title">Siirtolista</div>
        <div id="moves-list-container" id="style-scroll">
            <div id="moves-list"></div>
        </div>
    </div>

    <div id="control-panel">
        <div id="move-indicator">Valmiina</div>
        <button id="btn-prev" onclick="stepBackward()">Edellinen siirto</button>
        <button id="btn-step" onclick="stepForward()">Seuraava siirto</button>
        <button id="btn-play" onclick="togglePlay()">Toista kaikki</button>
        <button id="btn-reset" onclick="resetCube()">Nollaa</button>
        <div id="status">Siirrot: 0 / 0</div>
    </div>

    <script>
        const initialCubies = /*CUBE_DATA*/ [];
        const movesList = /*MOVES_DATA*/ [];

        const scene = new THREE.Scene();
        const camera = new THREE.PerspectiveCamera(45, window.innerWidth / window.innerHeight, 0.1, 100);
        camera.position.set(5, 5, 8);

        const renderer = new THREE.WebGLRenderer({ antialias: true });
        renderer.setSize(window.innerWidth, window.innerHeight);
        document.body.appendChild(renderer.domElement);

        const controls = new THREE.OrbitControls(camera, renderer.domElement);
        controls.enableDamping = true;
        controls.dampingFactor = 0.05;

        scene.add(new THREE.AmbientLight(0xffffff, 0.8));
        const dirLight = new THREE.DirectionalLight(0xffffff, 0.4);
        dirLight.position.set(5, 10, 7);
        scene.add(dirLight);

        let cubieMeshes = [];

        function createCube(data) {
            cubieMeshes.forEach(mesh => scene.remove(mesh));
            cubieMeshes = [];

            const geometry = new THREE.BoxGeometry(0.97, 0.97, 0.97);
            const faceOrder = ['right', 'left', 'up', 'down', 'front', 'back'];

            data.forEach(cubie => {
                const materials = faceOrder.map(faceName => {
                    return new THREE.MeshLambertMaterial({ color: cubie.faces[faceName] });
                });

                const mesh = new THREE.Mesh(geometry, materials);
                mesh.position.set(cubie.x, cubie.y, cubie.z);

                const edges = new THREE.EdgesGeometry(geometry);
                const line = new THREE.LineSegments(edges, new THREE.LineBasicMaterial({ color: 0x000000 }));
                mesh.add(line);

                scene.add(mesh);
                cubieMeshes.push(mesh);
            });
        }

        // LISÄTTY: Generoidaan siirtolista sivupaneeliin
        function initMovesSidebar() {
            const container = document.getElementById("moves-list");
            container.innerHTML = "";
            movesList.forEach((move, index) => {
                const div = document.createElement("div");
                div.className = "move-item";
                div.id = "move-item-" + index;
                div.innerText = (index + 1) + ". " + move;
                container.appendChild(div);
            });
        }

        createCube(initialCubies);
        initMovesSidebar();

        // --- ANIMAATIO-MOOTTORI ---
        let currentMoveIndex = 0;
        let isPlayingAll = false;
        let isAnimating = false;
        let animationDirection = 1;

        const inverseMoves = {
            "U": "U'", "U'": "U", "D": "D'", "D'": "D",
            "R": "R'", "R'": "R", "L": "L'", "L'": "L",
            "F": "F'", "F'": "F", "B": "B'", "B'": "B"
        };

        const moveSpecs = {
            "U":  { axis: 'y', filter: p => p.y > 0.5,  angle: -Math.PI/2 },
            "U'": { axis: 'y', filter: p => p.y > 0.5,  angle: Math.PI/2 },
            "D":  { axis: 'y', filter: p => p.y < -0.5, angle: Math.PI/2 },
            "D'": { axis: 'y', filter: p => p.y < -0.5, angle: -Math.PI/2 },
            "R":  { axis: 'x', filter: p => p.x > 0.5,  angle: -Math.PI/2 },
            "R'": { axis: 'x', filter: p => p.x > 0.5,  angle: Math.PI/2 },
            "L":  { axis: 'x', filter: p => p.x < -0.5, angle: Math.PI/2 },
            "L'": { axis: 'x', filter: p => p.x < -0.5, angle: -Math.PI/2 },
            "F":  { axis: 'z', filter: p => p.z > 0.5,  angle: -Math.PI/2 },
            "F'": { axis: 'z', filter: p => p.z > 0.5,  angle: Math.PI/2 },
            "B":  { axis: 'z', filter: p => p.z < -0.5, angle: Math.PI/2 },
            "B'": { axis: 'z', filter: p => p.z < -0.5, angle: -Math.PI/2 }
        };

        let animationGroup = null;
        let animationAxis = 'y';
        let animationTargetAngle = 0;
        let animationCurrentAngle = 0;
        const animationSpeed = 0.025;

        function startMove(moveName, direction) {
            if (isAnimating) return;

            const spec = moveSpecs[moveName];
            if (!spec) return;

            isAnimating = true;
            animationDirection = direction;

            if (direction === 1) {
                document.getElementById("move-indicator").innerText = "Siirto: " + moveName;
            } else {
                document.getElementById("move-indicator").innerText = "Peruutetaan: " + inverseMoves[moveName];
            }

            animationGroup = new THREE.Group();
            scene.add(animationGroup);

            animationAxis = spec.axis;
            animationTargetAngle = spec.angle;
            animationCurrentAngle = 0;

            cubieMeshes.forEach(mesh => {
                const pos = {
                    x: Math.round(mesh.position.x),
                    y: Math.round(mesh.position.y),
                    z: Math.round(mesh.position.z)
                };
                if (spec.filter(pos)) {
                    animationGroup.attach(mesh);
                }
            });
        }

        function updateAnimation() {
            if (!isAnimating) return;

            const step = Math.sign(animationTargetAngle) * animationSpeed;
            animationCurrentAngle += step;

            if (animationAxis === 'x') animationGroup.rotation.x = animationCurrentAngle;
            else if (animationAxis === 'y') animationGroup.rotation.y = animationCurrentAngle;
            else if (animationAxis === 'z') animationGroup.rotation.z = animationCurrentAngle;

            if (Math.abs(animationCurrentAngle) >= Math.abs(animationTargetAngle)) {
                if (animationAxis === 'x') animationGroup.rotation.x = animationTargetAngle;
                else if (animationAxis === 'y') animationGroup.rotation.y = animationTargetAngle;
                else if (animationAxis === 'z') animationGroup.rotation.z = animationTargetAngle;

                const tempChildren = [...animationGroup.children];
                tempChildren.forEach(mesh => {
                    scene.attach(mesh);
                });

                scene.remove(animationGroup);
                animationGroup = null;
                isAnimating = false;

                if (animationDirection === 1) {
                    currentMoveIndex++;
                } else {
                    currentMoveIndex--;
                }

                updateUI();

                if (isPlayingAll && animationDirection === 1) {
                    if (currentMoveIndex < movesList.length) {
                        setTimeout(() => startMove(movesList[currentMoveIndex], 1), 100);
                    } else {
                        isPlayingAll = false;
                        document.getElementById("btn-play").innerText = "Toista kaikki";
                        document.getElementById("move-indicator").innerText = "Valmis!";
                    }
                }
            }
        }

        function updateUI() {
            document.getElementById("status").innerText = "Siirto: " + currentMoveIndex + " / " + movesList.length;

            document.getElementById("btn-step").disabled = currentMoveIndex >= movesList.length || isPlayingAll;
            document.getElementById("btn-prev").disabled = currentMoveIndex <= 0 || isPlayingAll;

            if (!isAnimating && currentMoveIndex < movesList.length && !isPlayingAll) {
                document.getElementById("move-indicator").innerText = "Seuraavana: " + movesList[currentMoveIndex];
            } else if (!isAnimating && currentMoveIndex === movesList.length) {
                document.getElementById("move-indicator").innerText = "Valmis!";
            }

            // LISÄTTY: Päivitetään sivupaneelin siirtojen korostukset ja hoidetaan autoscroll
            for (let i = 0; i < movesList.length; i++) {
                const el = document.getElementById("move-item-" + i);
                if (el) {
                    el.className = "move-item"; // Nollataan tyyli

                    if (i < currentMoveIndex) {
                        el.classList.add("done");
                    } else if (i === currentMoveIndex) {
                        el.classList.add("active");
                        // Rullataan lista automaattisesti siten, että aktiivinen näkyy keskellä
                        el.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
                    }
                }
            }
        }

        function stepForward() {
            if (currentMoveIndex < movesList.length && !isAnimating) {
                startMove(movesList[currentMoveIndex], 1);
            }
        }

        function stepBackward() {
            if (currentMoveIndex > 0 && !isAnimating) {
                const lastMove = movesList[currentMoveIndex - 1];
                const undoneMove = inverseMoves[lastMove];
                startMove(undoneMove, -1);
            }
        }

        function togglePlay() {
            if (isPlayingAll) {
                isPlayingAll = false;
                document.getElementById("btn-play").innerText = "Toista kaikki";
            } else {
                if (currentMoveIndex >= movesList.length) {
                    resetCube();
                }
                isPlayingAll = true;
                document.getElementById("btn-play").innerText = "Pysäytä";
                stepForward();
            }
            updateUI();
        }

        function resetCube() {
            isPlayingAll = false;
            isAnimating = false;
            currentMoveIndex = 0;
            if (animationGroup) {
                scene.remove(animationGroup);
                animationGroup = null;
            }
            createCube(initialCubies);
            document.getElementById("btn-play").innerText = "Toista kaikki";
            document.getElementById("move-indicator").innerText = "Valmiina";
            updateUI();
        }

        updateUI();

        function animate() {
            requestAnimationFrame(animate);
            controls.update();
            updateAnimation();
            renderer.render(scene, camera);
        }
        animate();

        window.addEventListener('resize', () => {
            camera.aspect = window.innerWidth / window.innerHeight;
            camera.updateProjectionMatrix();
            renderer.setSize(window.innerWidth, window.innerHeight);
        });
    </script>
</body>
</html>"""
}
