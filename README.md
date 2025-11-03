# AstrumLagFixer

Plugin de otimização para servidores Minecraft Survival que remove lag causado por excesso de entidades, itens e projéteis, mantendo a experiência de gameplay intacta.

## Características

### Limpeza Inteligente de Itens
- Remove apenas itens que estão no chão há muito tempo (configurável)
- **Protege automaticamente itens raros** como Netherite, Diamantes, Elytra, etc.
- Protege itens com encantamentos raros (Mending, Infinity, etc.)
- Protege itens nomeados com bigorna
- Protege itens de jogadores que morreram recentemente

### Controle de Mobs
- Limita quantidade de mobs por chunk
- Foco em mobs hostis (opcional)
- **Nunca remove** animais domesticados, villagers, cavalos, etc.
- Protege mobs nomeados com name tag
- Protege mobs com equipamento customizado

### Gerenciamento de Projéteis
- Remove flechas e tridentes presos após tempo configurável
- Limita quantidade de projéteis por chunk
- Evita acúmulo que causa lag

### Otimizações Adicionais
- Merge automático de itens empilháveis próximos
- Limite de XP orbs por área
- Redução de colisões em farms

## Comandos

| Comando | Descrição | Permissão |
|---------|-----------|-----------|
| `/lagfixer reload` | Recarrega as configurações | `lagfixer.use` |
| `/lagfixer clear` | Executa limpeza manual completa | `lagfixer.use` |
| `/lagfixer info` | Mostra estatísticas do servidor | `lagfixer.use` |
| `/clearmobs` | Limpa apenas mobs | `lagfixer.clearmobs` |
| `/clearitems` | Limpa apenas itens | `lagfixer.clearitems` |

**Aliases:** `/lf`, `/lag`

## Permissões

- `lagfixer.use` - Permite usar comandos principais (padrão: op)
- `lagfixer.clearmobs` - Permite limpar mobs manualmente (padrão: op)
- `lagfixer.clearitems` - Permite limpar itens manualmente (padrão: op)
- `lagfixer.bypass` - Itens dropados por jogadores com essa permissão não serão removidos

## Configuração

O arquivo `config.yml` é extremamente configurável e já vem com valores balanceados para survival.

### Principais Configurações

```yaml
general:
  auto-clear-interval: 10  # Minutos entre limpezas
  warnings-enabled: true   # Avisar jogadores antes da limpeza

items:
  minimum-lifetime: 120     # Segundos antes de um item poder ser removido
  protect-death-items: true # Proteger itens de mortes recentes
  protect-enchanted: true   # Proteger itens com encantamentos raros
  protect-named-items: true # Proteger itens nomeados

mobs:
  only-hostile: true        # Remover apenas mobs hostis
  max-per-chunk: 8         # Máximo de mobs do mesmo tipo por chunk
  protect-named: true       # Proteger mobs com name tag
  protect-tamed: true       # Proteger animais domesticados
```

### Itens Protegidos (Nunca Removidos)

Por padrão, estes itens **nunca** serão removidos:
- Netherite (todos os itens)
- Diamantes e blocos
- Esmeraldas e blocos
- Nether Star
- Elytra
- Maçã Dourada Encantada
- Totem da Imortalidade
- Ovo de Dragão
- Coração do Mar
- Tridente
- Discos de música raros

Você pode adicionar ou remover itens desta lista no `config.yml`.

## Instalação

1. Compile o plugin usando Maven:
   ```bash
   mvn clean package
   ```

2. Copie o arquivo `.jar` gerado na pasta `target/` para a pasta `plugins/` do seu servidor

3. Reinicie o servidor

4. Configure o arquivo `config.yml` gerado em `plugins/AstrumLagFixer/`

## Compilação

### Requisitos
- Java 17 ou superior
- Maven

### Comandos
```bash
# Compilar
mvn clean package

# Compilar sem testes
mvn clean package -DskipTests
```

O arquivo `.jar` será gerado em `target/AstrumLagFixer-1.0-SNAPSHOT.jar`

## Compatibilidade

- **Minecraft:** 1.21.x (testado em 1.21.8, preparado para 1.21.10)
- **Servidor:** Spigot, Paper, Purpur
- **Java:** 17+

## Balanceamento para Survival

Este plugin foi especialmente configurado para servidores survival:

✅ **Não interfere no gameplay**
- Itens raros são sempre protegidos
- Tempo generoso antes de remover itens (2 minutos padrão)
- Animais e mobs importantes nunca são removidos

✅ **Avisos aos jogadores**
- Sistema de countdown antes da limpeza
- Mensagens configuráveis

✅ **Altamente configurável**
- Ajuste cada aspecto da limpeza
- Desabilite funcionalidades que não precisa
- Configure mundos específicos

## Suporte

Para reportar bugs ou sugerir melhorias, abra uma issue no repositório.

## Licença

Este projeto está sob a licença MIT.

---

**Desenvolvido por gbmv33**
