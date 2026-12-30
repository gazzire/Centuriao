"""A página só pode usar telas que existem e não prometer o que não faz."""
import pathlib
import re
import unittest

PAGINA = (pathlib.Path(__file__).parent.parent / "index.html").read_text(encoding="utf-8")
TELAS_ANDROID = (pathlib.Path(__file__).parent.parent / "android/src/br/centuriao/MainActivity.java").read_text(encoding="utf-8")


class Pagina(unittest.TestCase):
    def test_codigo_so_usa_elementos_que_existem(self):
        usados = set(re.findall(r"\$\('(\w+)'\)", PAGINA))
        existentes = set(re.findall(r'id="(\w+)"', PAGINA))
        self.assertEqual(usados - existentes, set())

    def test_nao_promete_o_que_nao_faz(self):
        for promessa in ("Buscar nas três fontes", "conferência diária"):
            self.assertNotIn(promessa, PAGINA)

    def test_app_android_nao_promete_o_que_nao_faz(self):
        for promessa in ("entra pelo acesso oficial", "entrar pelo acesso", "pode entrar",
                         "retomar a guarda pelo", "receber aviso"):
            self.assertNotIn(promessa, TELAS_ANDROID)

    def test_texto_de_fora_nao_vira_codigo(self):
        self.assertIn("const h=t=>", PAGINA)
        for solto in ("<b>${r.titulo}", "<small>${r.detalhe}", "${a.nome}", "${a.endereco}", "${d}", "${v.cve.id}",
                      "${(v.cve", "${a.conhecido?a.nome", "${a.minha?a.nome", "'+n+'", "para '+dominio+"):
            self.assertNotIn(solto, PAGINA)


if __name__ == "__main__":
    unittest.main()
