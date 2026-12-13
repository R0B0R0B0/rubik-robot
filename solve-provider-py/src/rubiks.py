import random

import twophase.solver as sv

U = "R L F2 B2 R' L' D R L F2 B2 R' L'"
U_prime = "R L F2 B2 R' L' D' R L F2 B2 R' L'"
U2 = "R L F2 B2 R' L' D2 R L F2 B2 R' L'"

def solve(cube: str) -> str:
    """
    Takes a cube definition string and returns its solution given by the algorithm.  
    ex. solve("UUUUUUUUUBBBRRRRRRRRRFFFFFFDDDDDDDDDFFFLLLLLLLLLBBBBBB") == "U3"
    """
    #solve = sv.solve(cube, 19, 2)
    return sv.solve(cube, 1, 1)

def canonize(solution: str) -> str:
    """
    Converts a solution string into what the rest of the program expects. ex. "R3 L1 F2" -> "R' L F2".  
    Also replaces U side moves with equivalent sequences.
    """
    parenth = solution.index("(")
    solution = solution[:parenth-1]
    solution = solution.replace("1", "")
    solution = solution.replace("3", "'")
    solution = solution.replace("U'", U_prime)
    solution = solution.replace("U2", U2)
    solution = solution.replace("U", U)
    return solution

def random_moves():
    """
    Generates a string of 25 random rubiks cube moves.  
    Excludes the U side.  
    Never generates subsequent moves on the same side.  
    Modifier weights: none=3, invert=1, twice=1
    """
    moves = []
    prev_side = None
    for _ in range(25):
        while (side := "RFDLB"[random.randrange(5)]) == prev_side:
            pass
        modifier = ["", "", "", "'", "2"][random.randrange(5)]
        moves.append(side + modifier)
        prev_side = side
    return " ".join(moves)

def invert_moves(moves_str: str) -> str:
    "Takes a string of rubik's cube moves and returns a string of the moves done in reverse."
    moves = moves_str.split(" ")
    inverted = [invert_single_move(move) for move in reversed(moves)]
    return " ".join(inverted)

def invert_single_move(move):
    if len(move) == 2:
        if move[1] == "2":
            return move
        elif move[1] == "'":
            return move[0]
    return move + "'"