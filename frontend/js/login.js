const formLogin = document.getElementById("form-login");
const formCadastro = document.getElementById("form-cadastro");
const abaLogin = document.getElementById("aba-login");
const abaCadastro = document.getElementById("aba-cadastro");
const caixaErro = document.getElementById("erro-login");
const caixaSucesso = document.getElementById("sucesso-login");

function limparMensagens() {
  caixaErro.classList.add("oculto");
  caixaSucesso.classList.add("oculto");
}

function mostrarErro(mensagem) {
  caixaSucesso.classList.add("oculto");
  caixaErro.textContent = mensagem;
  caixaErro.classList.remove("oculto");
}

function mostrarSucesso(mensagem) {
  caixaErro.classList.add("oculto");
  caixaSucesso.textContent = mensagem;
  caixaSucesso.classList.remove("oculto");
}

function alternarAba(modo) {
  const exibirCadastro = modo === "cadastro";
  formLogin.classList.toggle("oculto", exibirCadastro);
  formCadastro.classList.toggle("oculto", !exibirCadastro);
  abaLogin.classList.toggle("ativa", !exibirCadastro);
  abaCadastro.classList.toggle("ativa", exibirCadastro);
  abaLogin.setAttribute("aria-selected", String(!exibirCadastro));
  abaCadastro.setAttribute("aria-selected", String(exibirCadastro));
  document.title = exibirCadastro ? "Criar conta · ManageEdu" : "Entrar · ManageEdu";
  limparMensagens();
}

abaLogin.addEventListener("click", () => alternarAba("login"));
abaCadastro.addEventListener("click", () => alternarAba("cadastro"));

async function verificarSessaoExistente() {
  try {
    await Api.usuarioAtual({ ignorar401: true });
    window.location.href = "painel.html";
  } catch (erro) {}
}

formLogin.addEventListener("submit", (evento) => {
  evento.preventDefault();
  limparMensagens();

  enviarFormulario(formLogin, async () => {
    const { email, senha } = dadosFormulario(formLogin);
    try {
      await Api.login(email, senha);
      await garantirCsrf();
      window.location.href = "painel.html";
    } catch (erro) {
      mostrarErro(erro.message);
    }
  });
});

formCadastro.addEventListener("submit", (evento) => {
  evento.preventDefault();
  limparMensagens();

  const { nome, email, senha, confirmarSenha } = dadosFormulario(formCadastro);
  if (senha !== confirmarSenha) {
    mostrarErro("As senhas não conferem.");
    return;
  }

  enviarFormulario(formCadastro, async () => {
    try {
      await Api.cadastrar(nome, email, senha);
      formCadastro.reset();
      alternarAba("login");
      document.getElementById("email").value = email;
      document.getElementById("senha").focus();
      mostrarSucesso("Conta criada com sucesso! Faça login para continuar.");
    } catch (erro) {
      mostrarErro(erro.message);
    }
  });
});

verificarSessaoExistente();
