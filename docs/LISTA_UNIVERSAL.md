# Lista universal

A lista que já vem com o app. Quem baixa e instala entra direto.

- O endereço da lista NÃO está em nenhum arquivo do GitHub.
- O app guarda só o endereço de uma "ponte" (Cloudflare Worker `asc-lista`), que guarda o endereço verdadeiro como segredo.
- O endereço da ponte vem do Secret `UNIVERSAL_LIST_URL` (GitHub > Settings > Secrets and variables > Actions). O workflow `apk.yml` cria `assets/u.dat` só na hora de compilar (não vai para o repositório).
- Sem o Secret, o app sai sem lista universal e mostra o login normal.
- Trocar de lista: Ajustes > Trocar de lista. Voltar: botão "Usar a lista do ASC Cine" na tela de login.
- Limite: quem analisar o tráfego de rede pode ver o endereço da ponte e os dos vídeos. O endereço verdadeiro fica só na ponte.
- Trocar a lista verdadeira: só na ponte (variável secreta `LIST_URL`), sem app novo.
