from app.ml.text_tokenizer import BUCKETS, MAX_NGRAMS, fnv1a32, normalize, tokenize


def test_fnv1a_reference_values():
    # Valeurs de référence publiées de FNV-1a 32 bits.
    assert fnv1a32(b"") == 0x811C9DC5
    assert fnv1a32(b"a") == 0xE40C292C
    assert fnv1a32(b"foobar") == 0xBF9CF968


def test_normalization_is_stable():
    assert normalize("  Votre  CODE\nest 1234 ") == "votre code est 0000"
    assert normalize("Reçu 25 000 F") == "reçu 00 000 f"


def test_ids_are_in_range_and_fixed_length():
    ids = tokenize("Cher client, votre compte Flooz sera bloqué. Confirmez votre code secret ici.")
    assert len(ids) == MAX_NGRAMS and all(0 <= i < BUCKETS for i in ids)
    short = tokenize("ok")
    assert short.count(0) > MAX_NGRAMS - 10 and len(short) == MAX_NGRAMS


def test_amounts_and_digits_do_not_change_ids():
    assert tokenize("Vous avez reçu 25000 F") == tokenize("Vous avez reçu 98765 F")


def test_a_small_typo_keeps_most_ngrams():
    a, b = set(tokenize("confirmez votre code secret")), set(tokenize("confirmez votre c0de secret"))
    assert len(a & b) / len(a) > 0.6
