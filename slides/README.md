# Apresentação do AgendaFácil

Na raiz do repositório, com Node.js 22 ou superior:

```bash
npm --prefix slides ci
npm --prefix slides run dev
```

Abra <http://localhost:3030/> para apresentar. Use <http://localhost:3030/presenter/1> para ver as notas de fala, os arquivos e os comandos de demonstração. Na gravação, alterne a janela dos slides com as telas reais indicadas nas notas.

- [Slides e notas](slides.md)
- [Roteiro completo da equipe](../docs/roteiro-video.md)
- [Evidência Maven da reexecução](public/evidencias/maven-2026-12-09.txt)
- [Relatório Cucumber versionado](../docs/evidencias/bdd/cucumber-report.html)
- [Logs dos experimentos k6](../docs/evidencias/desempenho)

Para gerar a versão estática em `slides/dist`, rode `npm --prefix slides run build`.
