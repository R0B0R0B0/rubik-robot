#WOWRYYBBOYOOGOGBRGYWBRGRYYWOGROWYBGYRWRYRBOBGGWGWBBROW
def muunna_varit():
    # Määritellään muunnostaulukko (kirjainkoosta riippumaton)
    muunnos = {
        'w': 'D',
        'y': 'U',
        'r': 'L',
        'b': 'B',
        'g': 'F',
        'o': 'R'
    }
    
    sallitut_kirjaimet = set(muunnos.keys())
    tavoitemaara = 9 * 6  # 54 merkkiä
    syote_puskuri = ""

    print("--- Rubikin kuution värikooderi ---")
    print("Syötä värejä (w, y, r, b, g, o). Yhteensä tarvitaan 54 kirjainta.")
    print("Voit syöttää kirjaimet kerralla tai useassa osassa.")
    print("-" * 35)

    while True:
        nykyinen_pituus = len(syote_puskuri)
        
        # Kerätään merkkejä, kunnes vähintään 54 merkkiä täynnä
        if nykyinen_pituus < tavoitemaara:
            uusi_syote = input(f"Syötteitä koossa ({nykyinen_pituus}/{tavoitemaara}). Syötä lisää: ")
            # Poistetaan tyhjät välimerkit ja lisätään puskuriin
            syote_puskuri += "".join(uusi_syote.strip().lower().split())
            continue

        # Kun merkkejä on vähintään 54, suoritetaan tarkistukset
        print("\nAnalysoidaan syötettä...")
        
        virheellinen = False
        virheviestit = []
        
        # 1. Tarkistetaan pituus
        if len(syote_puskuri) != tavoitemaara:
            virheellinen = True
            virheviestit.append(f"Syötteessä on väärä määrä merkkejä ({len(syote_puskuri)} kpl, pitäisi olla tasan {tavoitemaara}).")

        # 2. Tarkistetaan laittomat merkit ja lasketaan kirjainten määrät
        kirjain_laskuri = {k: 0 for k in sallitut_kirjaimet}
        laittomat_merkit = set()
        
        for merkki in syote_puskuri:
            if merkki not in sallitut_kirjaimet:
                laittomat_merkit.add(merkki)
                virheellinen = True
            else:
                kirjain_laskuri[merkki] += 1

        if laittomat_merkit:
            virheviestit.append(f"Syöte sisältää laittomia merkkejä: {', '.join(sorted(laittomat_merkit))}")

        # 3. Tarkistetaan, että sallittuja kirjaimia on tasan 9 kpl kutakin
        # (Tehdään tämä vain jos pituus oli oikein, jotta raportti on selkeä)
        if len(syote_puskuri) == tavoitemaara:
            virheelliset_maarat = []
            for kirjain, maara in kirjain_laskuri.items():
                if maara != 9:
                    virheellinen = True
                    virheelliset_maarat.append(f"'{kirjain.upper()}' ({maara} kpl)")
            
            if virheelliset_maarat:
                virheviestit.append(f"Kirjaimia ei ole tasan 9 kpl: {', '.join(virheelliset_maarat)}")

        # JOS LÖYTYI VIRHE: Tulostetaan virheellinen string ja virheet
        if virheellinen:
            print("\n" + "!" * 50)
            print("VIRHEELLINEN SYÖTE DETEKTOITU!")
            print(f"Virheellinen merkkijono oli: {syote_puskuri.upper()}")
            print("\nHylkäämisen syyt:")
            for viesti in virheviestit:
                print(f" - {viesti}")
            print("!" * 50 + "\n")
            
            # Nollataan puskuri ja aloitetaan alusta
            print("Aloitetaan alusta. Syötä uusi sarja.\n")
            syote_puskuri = ""
            continue

        # JOS KAIKKI OK: Tehdään muunnos ja tulostetaan valmis string
        valmis_merkkijono = "".join(muunnos[merkki] for merkki in syote_puskuri)
        
        print("\n" + "=" * 50)
        print("TARKISTUS ONNISTUI!")
        print(f"Alkuperäinen syöte:   {syote_puskuri.upper()}")
        print(f"Muunnettu merkkijono: {valmis_merkkijono}")
        print("=" * 50)
        break

if __name__ == "__main__":
    muunna_varit()
