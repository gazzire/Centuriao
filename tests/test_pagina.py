"""A página só pode usar telas que existem e não prometer o que não faz."""
import pathlib
import re
import unittest

PAGINA = (pathlib.Path(__file__).parent.parent / "index.html").read_text(encoding="utf-8")


class Pagina(unittest.TestCase):
    def test_codigo_so_usa_elementos_que_existem(self):
        usados = set(re.findall(r"\$\('(\w+)'\)", PAGINA))
        existentes = set(re.findall(r'id="(\w+)"', PAGINA))
        self.assertEqual(usados - existentes, set())

    def test_nao_promete_o_que_nao_faz(self):
        for promessa in ("Buscar nas três fontes", "conferência diária"):
            self.assertNotIn(promessa, PAGINA)


if __name__ == "__main__":
    unittest.main()
