#DRLDUDDRRDNDLRURFLRUFLFBRLUUDFDDRUUFBFBFLUBBBFBLFBLUBL
from collections import Counter


def tarkista_ja_selita(merkkijono):
    # Lasketaan kaikkien merkkien määrät
    laskuri = Counter(merkkijono)

    # Määritellään tarkistettavat merkit (Rubikin kuution sivut)
    tarkistettavat = ["U", "D", "L", "R", "F", "B"]

    virheet = []
    tilanne = {}

    # Käydään jokainen merkki läpi ja tarkistetaan onko sitä tasan 9
    for merkki in tarkistettavat:
        maara = laskuri[merkki]
        tilanne[merkki] = maara

        if maara > 9:
            erotus = maara - 9
            virheet.append(
                f"Merkkiä '{merkki}' on LIIKAA: {maara} kpl (pitäisi olla 9, eli {erotus} liikaa)"
            )
        elif maara < 9:
            erotus = 9 - maara
            virheet.append(
                f"Merkkiä '{merkki}' on LIIAN VÄHÄN: {maara} kpl (pitäisi olla 9, eli {erotus} puuttuu)"
            )

    # Tulostetaan tulokset
    if not virheet:
        print("✅ TARKISTUS ONNISTUI: Jokaista merkkiä on tasan 9 kappaletta!")
        return True
    else:
        print("❌ TARKISTUS EPÄONNISTUI Seuraavista syistä:")
        for virhe in virheet:
            print(f"  - {virhe}")

        print("\nYhteenveto merkkien määristä:")
        for merkki, maara in tilanne.items():
            tila = "OK" if maara == 9 else "VIRHE"
            print(f"  {merkki}: {maara} kpl ({tila})")

        return False


# ==========================================
# TESTATAAN SINUN MERKKIJONOLLASI:
# ==========================================

testijono = "DRLDUDDRRDRDLRURFLRUFLFBRLUUDFDDRUUFBFBFLUBBBFBLFBLUBL"

print("Ajetaan testi merkkijonolle...\n")
tarkista_ja_selita(testijono)
