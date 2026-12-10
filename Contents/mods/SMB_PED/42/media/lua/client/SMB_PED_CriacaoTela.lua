--        __     __
-- _|_   (_ ||\/|__) /\ _ _ _ _|   _
--  |    __)||  |__)/--|_| (_(_||_|/_
--                     |

require "ISUI/ISComboBox"
require "ISUI/ISButton"
require "ISUI/ISLabel"
require "ISUI/ISRect"
require "ISUI/ISColorPicker"
require "RadioCom/ISUIRadio/ISSliderPanel"
require "OptionScreens/CharacterCreationMain"
require "OptionScreens/CoopCharacterCreationMain"
require "OptionScreens/CoopCharacterCreation"
require "SMB_PED_CriacaoDados"

local SMB_PED_TELA_FONTE_PEQUENA = getTextManager():getFontHeight(UIFont.Small) -- Altura da fonte pequena, a mesma conta da criacao vanilla 42.22.2.
local SMB_PED_TELA_FONTE_MEDIA = getTextManager():getFontHeight(UIFont.Medium) -- Altura da fonte media dos cabecalhos de secao.
local SMB_PED_TELA_BORDA = 10 -- UI_BORDER_SPACING da criacao vanilla 42.22.2.
local SMB_PED_TELA_BOTAO = SMB_PED_TELA_FONTE_PEQUENA + 6 -- BUTTON_HGT da criacao vanilla 42.22.2.
local SMB_PED_TELA_ORIGINAL = { -- Originais da criacao; cada embrulho do PED chama o original primeiro.
    corpo = CharacterCreationMain.createBodyTypeBtn,
    desabilitar = CharacterCreationMain.disableBtn,
    sexo = CharacterCreationMain.onGenderSelected,
    aleatorio = CharacterCreationMain.onRandomCharacter,
    preset = CharacterCreationMain.loadOutfit,
    salvar = CharacterCreationMain.saveBuildStep2,
    opcao = CharacterCreationMain.onOptionMouseDown,
    opcaoCoop = CoopCharacterCreationMain.onOptionMouseDown,
    visivel = CharacterCreationMain.setVisible,
    pele = CharacterCreationMain.onSkinColorPicked,
    corCabelo = CharacterCreationMain.onHairColorPicked,
    joypad = CharacterCreationMainCharacterPanel.loadJoypadButtons,
}
local SMB_PED_TELA_EXPRESSAO = {homem = "Base.SMB_PED_Expressao", mulher = "Base.SMB_PED_KateExpressao"} -- Peca de expressao do rosto por sexo; o tom de pele vem no fim do nome, como no rosto em jogo.
local SMB_PED_TELA_CICLO = { -- Estados do rosto da previa (indices de SMB_PED_ROSTO_NOMES) e quanto tempo cada um fica, em ms; o neutro e o repouso entre as atuacoes.
    {0, 2600}, {1, 1400}, {0, 2200}, {13, 1800}, {0, 2600}, {11, 1100}, {0, 2400}, {17, 900},
}
local SMB_PED_TELA_PENDENTE = {} -- Pedido congelado no JOGAR, por numero de jogador, ate o OnCreatePlayer.
local SMB_PED_TELA_ENVIADO = {} -- Ultimo pedido entregue a bomba de envio, por numero de jogador.
local SMB_PED_TELA_ENVIOS = {} -- Pedidos esperando identidade online ou resposta do servidor, por numero de jogador.
local SMB_PED_TELA_RESPOSTA = {ficha = {}, admin = {}} -- Ultima resposta do servidor, por comando e usuario.
local SMB_PED_TELA_REENVIO_MS = {1000, 2000, 4000, 8000} -- Espera antes de cada reenvio do pedido ainda sem resposta.
local SMB_PED_TELA_TENTATIVAS = 8 -- Envios do mesmo pedido antes de desistir; o servidor adota pelo visual na entrada.
local SMB_PED_TELA_PESO_DOS_TRAITS = {{"EMACIATED", 50}, {"VERY_UNDERWEIGHT", 60}, {"UNDERWEIGHT", 70}, {"OVERWEIGHT", 95}, {"OBESE", 105}} -- Peso do nascimento por trait, na ordem do Nutrition.applyWeightFromTraits da 42.22.2; o ultimo que o personagem tiver vale.
local SMB_PED_TELA_PESO_PADRAO = 80 -- Peso do Nutrition novo da 42.22.2, sem trait de peso.
local SMB_PED_TELA_FORCA_PADRAO = 5 -- Forca de partida do applyTraits e do checkXPBoost da 42.22.2, antes das bonificacoes.

function smbPedTelaLog(texto)
    print("[SMB_PED] criacao " .. tostring(texto))
end

function smbPedTelaRotulo(self, texto)
    local rotulo = ISLabel:new(0, 0, SMB_PED_TELA_BOTAO, texto, 1, 1, 1, 1, UIFont.Small)
    rotulo:initialise()
    rotulo:instantiate()
    rotulo.smbPedDono = true
    self.characterPanel:addChild(rotulo)
    table.insert(self.characterPanel.repos2Table, rotulo)
    return rotulo
end

function smbPedTelaControle(self, controle)
    controle.smbPedDono = true
    self.characterPanel:addChild(controle)
    table.insert(self.characterPanel.comboResizeTable, controle)
    table.insert(self.characterPanel.repos3Table, controle)
    return controle
end

function smbPedTelaLista(self, funcao, chaves, primeiro)
    local combo = ISComboBox:new(0, 0, 0, SMB_PED_TELA_BOTAO, self, funcao)
    combo:initialise()
    for indice, chave in ipairs(chaves) do
        combo:addOptionWithData(getText(chave), primeiro + indice - 1)
    end
    return smbPedTelaControle(self, combo)
end

function smbPedTelaTextoMetros(degrau, feminino)
    local centimetros = math.floor(smbPedCriacaoMetros(degrau, feminino) * 100 + 0.5)
    local resto = centimetros % 100
    local textoResto = tostring(resto)
    if resto < 10 then textoResto = "0" .. textoResto end
    return getText("UI_SMB_PED_Metros", tostring(math.floor(centimetros / 100)), textoResto)
end

function smbPedTelaTextoAltura(degrau, feminino)
    return getText("UI_SMB_PED_Altura", smbPedTelaTextoMetros(degrau, feminino))
end

function smbPedTelaLarguraColuna(self, st)
    local largura = self.columnWidth or 0
    local textos = {"UI_SMB_PED_Busto", "UI_SMB_PED_Gluteo", "UI_SMB_PED_Pelos", "UI_SMB_PED_Vitiligo", "UI_SMB_PED_CorOlhos", "UI_SMB_PED_BrancoOlho"}
    for _, chave in ipairs(textos) do
        largura = math.max(largura, getTextManager():MeasureStringX(UIFont.Small, getText(chave)))
    end
    for degrau = 1, SMB_PED_CRIACAO.alturaDegraus do
        largura = math.max(largura, getTextManager():MeasureStringX(UIFont.Small, smbPedTelaTextoAltura(degrau, false)))
        largura = math.max(largura, getTextManager():MeasureStringX(UIFont.Small, smbPedTelaTextoAltura(degrau, true)))
    end
    self.columnWidth = largura
    self.characterPanel.columnWidth = largura
end

function smbPedTelaCorpoDaFicha(self)
    self.smbPed.ficha.corpo = smbPedCriacaoCorposDaLista()[1]
end

function smbPedTelaMarcarBloco(st, controles)
    for _, controle in ipairs(controles) do
        st.bloco[controle] = true
    end
end

function smbPedTelaMontar(self)
    local desc = MainScreen.instance.desc
    local st = {bloco = {}, fim = nil, feminino = desc:isFemale()}
    self.smbPed = st
    st.topo = self.skinColorLbl:getY()
    st.rotuloAltura = smbPedTelaRotulo(self, smbPedTelaTextoAltura(SMB_PED_CRIACAO.alturaPadrao, st.feminino))
    st.rotuloAltura:setTooltip(getText("UI_SMB_PED_Dica_Fixo"))
    st.altura = ISSliderPanel:new(0, 0, 0, SMB_PED_TELA_BOTAO, self, smbPedTelaAoAltura)
    st.altura:initialise()
    st.altura:instantiate()
    st.altura:setValues(1, SMB_PED_CRIACAO.alturaDegraus, 1, 1, true)
    st.altura:setCurrentValue(SMB_PED_CRIACAO.alturaPadrao, true)
    smbPedTelaControle(self, st.altura)
    local niveisForma = {"UI_SMB_PED_Forma_Discreto", "UI_SMB_PED_Forma_Medio", "UI_SMB_PED_Forma_Saliente"}
    st.rotuloBusto = smbPedTelaRotulo(self, getText("UI_SMB_PED_Busto"))
    st.rotuloBusto:setTooltip(getText("UI_SMB_PED_Dica_Fixo"))
    st.busto = smbPedTelaLista(self, smbPedTelaAoBusto, niveisForma, 0)
    st.rotuloGluteo = smbPedTelaRotulo(self, getText("UI_SMB_PED_Gluteo"))
    st.rotuloGluteo:setTooltip(getText("UI_SMB_PED_Dica_Fixo"))
    st.gluteo = smbPedTelaLista(self, smbPedTelaAoGluteo, niveisForma, 0)
    st.rotuloPelos = smbPedTelaRotulo(self, getText("UI_SMB_PED_Pelos"))
    st.rotuloPelos:setTooltip(getText("UI_SMB_PED_Dica_Pelos"))
    st.pelos = smbPedTelaLista(self, smbPedTelaAoPelos, {"UI_SMB_PED_Pelos_Nenhum", "UI_SMB_PED_Pelos_Pouco", "UI_SMB_PED_Pelos_Medio", "UI_SMB_PED_Pelos_Muito"}, 0)
    st.rotuloVitiligo = smbPedTelaRotulo(self, getText("UI_SMB_PED_Vitiligo"))
    st.rotuloVitiligo:setTooltip(getText("UI_SMB_PED_Dica_Fixo"))
    st.vitiligo = smbPedTelaLista(self, smbPedTelaAoVitiligo, {"UI_SMB_PED_Vitiligo_Nenhum", "UI_SMB_PED_Vitiligo_Acrofacial", "UI_SMB_PED_Vitiligo_Generalizado"}, 0)
    st.cabecalhoOlhos = ISLabel:new(0, 0, SMB_PED_TELA_FONTE_MEDIA, getText("UI_SMB_PED_Olhos"), 1, 1, 1, 1, UIFont.Medium, true)
    st.cabecalhoOlhos:initialise()
    st.cabecalhoOlhos:instantiate()
    st.cabecalhoOlhos.smbPedDono = true
    self.characterPanel:addChild(st.cabecalhoOlhos)
    table.insert(self.characterPanel.reposTable, st.cabecalhoOlhos)
    st.divisorOlhos = ISRect:new(0, 0, 0, 1, 1, 0.3, 0.3, 0.3)
    st.divisorOlhos:setAnchorRight(false)
    st.divisorOlhos:initialise()
    st.divisorOlhos:instantiate()
    st.divisorOlhos.smbPedDono = true
    self.characterPanel:addChild(st.divisorOlhos)
    table.insert(self.characterPanel.dividerResizeTable, st.divisorOlhos)
    st.rotuloOlhoCor = smbPedTelaRotulo(self, getText("UI_SMB_PED_CorOlhos"))
    st.rotuloOlhoCor:setTooltip(getText("UI_SMB_PED_Dica_Fixo"))
    st.olhoCor = ISButton:new(0, 0, SMB_PED_TELA_BOTAO, SMB_PED_TELA_BOTAO, "", self, smbPedTelaAoBotaoOlho)
    st.olhoCor:initialise()
    st.olhoCor:instantiate()
    st.olhoCor.smbPedDono = true
    self.characterPanel:addChild(st.olhoCor)
    table.insert(self.characterPanel.repos3Table, st.olhoCor)
    local cores = {}
    for indice, cor in ipairs(SMB_PED_CRIACAO.coresOlho) do
        cores[indice] = {r = cor.r, g = cor.g, b = cor.b}
    end
    st.seletorOlho = ISColorPicker:new(0, 0, nil)
    st.seletorOlho:initialise()
    st.seletorOlho.keepOnScreen = true
    st.seletorOlho.pickedTarget = self
    st.seletorOlho.resetFocusTo = self.characterPanel
    st.seletorOlho:setColors(cores, #cores, 1)
    st.rotuloBranco = smbPedTelaRotulo(self, getText("UI_SMB_PED_BrancoOlho"))
    st.rotuloBranco:setTooltip(getText("UI_SMB_PED_Dica_Fixo"))
    st.branco = smbPedTelaLista(self, smbPedTelaAoBranco, {"UI_SMB_PED_Branco_Limpo", "UI_SMB_PED_Branco_Amarelado"}, 0)
    st.linhas = {
        {st.rotuloAltura, st.altura, soSmb = true},
        {st.rotuloBusto, st.busto, soMulher = true, soForma = true},
        {st.rotuloGluteo, st.gluteo, soMulher = true, soForma = true},
        {self.skinColorLbl, self.skinColorButton},
        {self.chestHairLbl, self.chestHairTickBox, st.rotuloPelos, st.pelos},
        {st.rotuloVitiligo, st.vitiligo},
    }
    st.linhasOlhos = {
        {st.rotuloOlhoCor, st.olhoCor},
        {st.rotuloBranco, st.branco},
    }
    for _, linha in ipairs(st.linhas) do smbPedTelaMarcarBloco(st, linha) end
    for _, linha in ipairs(st.linhasOlhos) do smbPedTelaMarcarBloco(st, linha) end
    smbPedTelaMarcarBloco(st, {st.cabecalhoOlhos, st.divisorOlhos})
    smbPedTelaLarguraColuna(self, st)
    st.ficha = smbPedCriacaoPadrao()
    smbPedTelaCorpoDaFicha(self)
    smbPedTelaAplicarDesc(self)
    smbPedTelaMostrar(self)
    smbPedTelaEstados(self)
    self.yOffset = smbPedTelaDispor(self)
end

function smbPedTelaCriarCorpo(self)
    SMB_PED_TELA_ORIGINAL.corpo(self)
    smbPedTelaMontar(self)
end

function smbPedTelaSelecionarDado(combo, dado)
    for indice = 1, #combo.options do
        if combo:getOptionData(indice) == dado then
            combo.selected = indice
            return
        end
    end
end

function smbPedTelaMostrar(self)
    local st = self.smbPed
    local ficha = st.ficha
    st.altura:setCurrentValue(ficha.altura, true)
    st.rotuloAltura:setNameWithoutMoving(smbPedTelaTextoAltura(ficha.altura, st.feminino))
    smbPedTelaSelecionarDado(st.busto, ficha.busto)
    smbPedTelaSelecionarDado(st.gluteo, ficha.gluteo)
    smbPedTelaSelecionarDado(st.pelos, ficha.pelos)
    smbPedTelaSelecionarDado(st.vitiligo, ficha.vitiligo)
    smbPedTelaSelecionarDado(st.branco, ficha.olhoBranco)
    local cor = SMB_PED_CRIACAO.coresOlho[ficha.olhoCor]
    st.olhoCor.backgroundColor = {r = cor.r, g = cor.g, b = cor.b, a = 1}
    st.olhoCor.backgroundColorEnabled = {r = cor.r, g = cor.g, b = cor.b, a = 1}
    st.olhoCor:setTooltip(getText("UI_SMB_PED_Olho_" .. cor.nome))
    st.seletorOlho.index = ficha.olhoCor
end

function smbPedTelaFisico()
    local peso, forca = SMB_PED_TELA_PESO_PADRAO, SMB_PED_TELA_FORCA_PADRAO
    local profissao = CharacterCreationProfession and CharacterCreationProfession.instance
    if profissao == nil then return {peso = peso, forca = forca} end
    local escolhidos = profissao.listboxTraitSelected and profissao.listboxTraitSelected.items or {}
    for _, par in ipairs(SMB_PED_TELA_PESO_DOS_TRAITS) do
        local trait = CharacterTrait[par[1]]
        for _, linha in pairs(escolhidos) do
            if trait ~= nil and linha.item ~= nil and linha.item:getType() == trait then peso = par[2] end
        end
    end
    local niveis = profissao.listboxXpBoost and profissao.listboxXpBoost.items or {}
    for _, linha in pairs(niveis) do
        if linha.item ~= nil and linha.item.perk == Perks.Strength then forca = linha.item.level end
    end
    return {peso = smbPedCriacaoLimitar(peso, 0, 255), forca = smbPedCriacaoLimitar(forca, 0, 10)}
end

function smbPedTelaAplicarDesc(self)
    local st = self.smbPed
    local desc = MainScreen.instance.desc
    if desc == nil then return end
    local visual = desc:getHumanVisual()
    st.feminino = desc:isFemale()
    if visual:getSkinTextureIndex() < 0 then visual:setSkinTextureIndex(ZombRand(SMB_PED_CRIACAO.tons)) end
    st.ficha = smbPedCriacaoNormalizar(st.ficha, st.feminino)
    st.fisico = smbPedTelaFisico()
    smbPedCriacaoAplicar(visual, st.ficha, st.feminino, st.fisico, true)
    smbPedTelaRosto(visual, st.feminino, st.ficha)
    if st.ficha.corpo == 0 and self.chestHairTickBox ~= nil then self.chestHairTickBox:setSelected(1, false) end
    if self.avatarPanel ~= nil then self.avatarPanel:setSurvivorDesc(desc) end
end

function smbPedTelaRosto(visual, feminino, ficha)
    if ficha.corpo ~= 0 or not smbPedCriacaoOlhosProntos(feminino) then return nil end
    local sexo = smbPedCriacaoSexo(feminino)
    local prefixo = SMB_PED_TELA_EXPRESSAO[sexo]
    local outro = SMB_PED_TELA_EXPRESSAO[smbPedCriacaoSexo(not feminino)]
    local tom = smbPedCriacaoTom(visual) - 1
    for velho = 0, SMB_PED_CRIACAO.tons - 1 do
        visual:removeBodyVisualFromItemType(outro .. tostring(velho))
        if velho ~= tom then visual:removeBodyVisualFromItemType(prefixo .. tostring(velho)) end
    end
    local tiposOutro = smbPedCriacaoTiposOlhos(not feminino)
    visual:removeBodyVisualFromItemType(tiposOutro.branco)
    visual:removeBodyVisualFromItemType(tiposOutro.olhar)
    local alvo = prefixo .. tostring(tom)
    if not smbPedCriacaoItemPronto(alvo) then return nil end
    if not visual:hasBodyVisualFromItemType(alvo) then visual:addBodyVisualFromItemType(alvo) end
    local item = smbPedCriacaoAchar(visual, alvo)
    if item ~= nil then item:setTextureChoice(0) end
    return item
end

function smbPedTelaRostoEstado(visual, feminino, ficha, estado)
    local item = smbPedCriacaoAchar(visual, SMB_PED_TELA_EXPRESSAO[smbPedCriacaoSexo(feminino)] .. tostring(smbPedCriacaoTom(visual) - 1))
    local olhar = smbPedCriacaoAchar(visual, smbPedCriacaoTiposOlhos(feminino).olhar)
    if item == nil or olhar == nil then return false end
    item:setTextureChoice(SMB_PED_ROSTO_EXPRESSAO[estado + 1])
    olhar:setTextureChoice((ficha.olhoCor - 1) * SMB_PED_ROSTO_OLHARES + SMB_PED_ROSTO_OLHAR[estado + 1])
    return true
end

function smbPedTelaRostoTique()
    local tela = CharacterCreationMain.instance
    if tela == nil or tela.smbPed == nil or tela.smbPed.ficha == nil or tela.avatarPanel == nil or not tela:isVisible() then return end
    local desc = MainScreen.instance.desc
    local st = tela.smbPed
    if desc == nil or st.ficha.corpo ~= 0 then return end
    local agora = getTimestampMs()
    local rosto = st.rosto
    if rosto == nil then
        rosto = {passo = 0, ate = 0}
        st.rosto = rosto
    end
    if agora < rosto.ate then return end
    rosto.passo = rosto.passo % #SMB_PED_TELA_CICLO + 1
    local passo = SMB_PED_TELA_CICLO[rosto.passo]
    rosto.ate = agora + passo[2]
    if smbPedTelaRostoEstado(desc:getHumanVisual(), st.feminino, st.ficha, passo[1]) then tela.avatarPanel:setSurvivorDesc(desc) end
end

function smbPedTelaHabilitar(controle, rotulo, ligado, dica)
    if controle.setEnabled ~= nil then controle:setEnabled(ligado) end
    if controle.setEnable ~= nil and controle.setEnabled == nil then controle:setEnable(ligado) end
    if controle.setToolTipMap ~= nil then
        if ligado then
            controle:setToolTipMap(nil)
        else
            controle:setToolTipMap({defaultTooltip = dica})
        end
    elseif controle.setTooltip ~= nil and not ligado then
        controle:setTooltip(dica)
    end
    if ligado then
        rotulo:setColor(1, 1, 1)
    else
        rotulo:setColor(0.5, 0.5, 0.5)
    end
end

function smbPedTelaEstados(self)
    local st = self.smbPed
    local smb = st.ficha.corpo == 0
    local dicaSmb = getText("UI_SMB_PED_Dica_SoSmb")
    smbPedTelaHabilitar(st.busto, st.rotuloBusto, smb, dicaSmb)
    smbPedTelaHabilitar(st.gluteo, st.rotuloGluteo, smb, dicaSmb)
    smbPedTelaHabilitar(st.pelos, st.rotuloPelos, smb, dicaSmb)
    smbPedTelaHabilitar(st.vitiligo, st.rotuloVitiligo, smb, dicaSmb)
    smbPedTelaHabilitar(st.branco, st.rotuloBranco, smb, dicaSmb)
    st.olhoCor:setEnable(smb)
    if smb then
        st.rotuloOlhoCor:setColor(1, 1, 1)
        st.olhoCor:setTooltip(getText("UI_SMB_PED_Olho_" .. SMB_PED_CRIACAO.coresOlho[st.ficha.olhoCor].nome))
    else
        st.rotuloOlhoCor:setColor(0.5, 0.5, 0.5)
        st.olhoCor:setTooltip(dicaSmb)
    end
    local peitoVanilla = not smb and not st.feminino
    self.chestHairLbl:setVisible(peitoVanilla)
    self.chestHairTickBox:setVisible(peitoVanilla)
    st.rotuloPelos:setVisible(not peitoVanilla)
    st.pelos:setVisible(not peitoVanilla)
end

function smbPedTelaLinhaVisivel(st, linha)
    if linha.soMulher and not st.feminino then return false end
    if linha.soForma and not SMB_PED_CRIACAO.bustoGluteoNaTela then return false end
    if linha.soSmb and st.ficha.corpo ~= 0 then return false end
    return true
end

function smbPedTelaDispor(self)
    local st = self.smbPed
    local y = st.topo
    local passo = SMB_PED_TELA_BOTAO + SMB_PED_TELA_BORDA
    for _, linha in ipairs(st.linhas) do
        local visivel = smbPedTelaLinhaVisivel(st, linha)
        local marcada = linha.soMulher or linha.soForma or linha.soSmb
        for _, controle in ipairs(linha) do
            if marcada then controle:setVisible(visivel) end
            if visivel then controle:setY(y) end
        end
        if visivel then y = y + passo end
    end
    st.cabecalhoOlhos:setY(y)
    st.divisorOlhos:setY(y + SMB_PED_TELA_FONTE_MEDIA + 5)
    y = y + SMB_PED_TELA_FONTE_MEDIA + 15
    for _, linha in ipairs(st.linhasOlhos) do
        for _, controle in ipairs(linha) do controle:setY(y) end
        y = y + passo
    end
    if st.fim ~= nil and y ~= st.fim then smbPedTelaDeslocar(self, st.fim, y - st.fim) end
    st.fim = y
    return y
end

function smbPedTelaDeslocar(self, limite, delta)
    local painel = self.characterPanel
    local st = self.smbPed
    for _, filho in pairs(painel.children) do
        if filho ~= painel.vscroll and not st.bloco[filho] and filho.getY ~= nil and filho:getY() >= limite then
            filho:setY(filho:getY() + delta)
        end
    end
end

function smbPedTelaRolagem(self)
    local painel = self.characterPanel
    local fundo = 0
    for _, filho in pairs(painel.children) do
        local visivel = filho.isVisible == nil or filho:isVisible()
        if filho ~= painel.vscroll and visivel and filho.getBottom ~= nil then fundo = math.max(fundo, filho:getBottom()) end
    end
    if fundo > 0 then painel:setScrollHeight(fundo + SMB_PED_TELA_BORDA) end
end

function smbPedTelaAtualizar(self)
    if self.smbPed == nil then return end
    if MainScreen.instance.desc ~= nil then self.smbPed.feminino = MainScreen.instance.desc:isFemale() end
    smbPedTelaEstados(self)
    smbPedTelaDispor(self)
    smbPedTelaRolagem(self)
    self.characterPanel:positionRelativeToScrollBar()
end

function smbPedTelaDesabilitar(self)
    local resultado = SMB_PED_TELA_ORIGINAL.desabilitar(self)
    smbPedTelaAtualizar(self)
    return resultado
end

function smbPedTelaMudou(self, recarregarJoypad)
    if self.smbPed == nil then return end
    smbPedTelaAplicarDesc(self)
    smbPedTelaMostrar(self)
    self:disableBtn()
    if recarregarJoypad then self:loadJoypadButtons() end
end

function smbPedTelaAoAltura(self, valor, slider)
    self.smbPed.ficha.altura = math.floor(valor + 0.5)
    smbPedTelaMudou(self, false)
end

function smbPedTelaAoBusto(self, combo)
    self.smbPed.ficha.busto = combo:getOptionData(combo.selected)
    smbPedTelaMudou(self, false)
end

function smbPedTelaAoGluteo(self, combo)
    self.smbPed.ficha.gluteo = combo:getOptionData(combo.selected)
    smbPedTelaMudou(self, false)
end

function smbPedTelaAoPelos(self, combo)
    self.smbPed.ficha.pelos = combo:getOptionData(combo.selected)
    smbPedTelaMudou(self, false)
end

function smbPedTelaAoVitiligo(self, combo)
    self.smbPed.ficha.vitiligo = combo:getOptionData(combo.selected)
    smbPedTelaMudou(self, false)
end

function smbPedTelaAoBranco(self, combo)
    self.smbPed.ficha.olhoBranco = combo:getOptionData(combo.selected)
    smbPedTelaMudou(self, false)
end

function smbPedTelaAoBotaoOlho(self, botao, x, y)
    local seletor = self.smbPed.seletorOlho
    seletor:setX(botao:getAbsoluteX())
    seletor:setY(botao:getAbsoluteY() + botao:getHeight())
    seletor:setPickedFunc(smbPedTelaAoOlhoEscolhido)
    local cor = botao.backgroundColor
    seletor:setInitialColor(ColorInfo.new(cor.r, cor.g, cor.b, 1))
    self:showColorPicker(seletor)
    if self.characterPanel.joyfocus then self.characterPanel.joyfocus.focus = seletor end
end

function smbPedTelaAoOlhoEscolhido(self, cor, soltou)
    self.smbPed.ficha.olhoCor = self.smbPed.seletorOlho.index
    smbPedTelaMudou(self, false)
end

function smbPedTelaSexo(self, combo)
    SMB_PED_TELA_ORIGINAL.sexo(self, combo)
    smbPedTelaMudou(self, true)
end

function smbPedTelaAleatorio(self)
    SMB_PED_TELA_ORIGINAL.aleatorio(self)
    if self.smbPed == nil then return end
    local visual = MainScreen.instance.desc:getHumanVisual()
    if visual:getSkinTextureIndex() < 0 then visual:setSkinTextureIndex(ZombRand(SMB_PED_CRIACAO.tons)) end
    self.smbPed.ficha = smbPedCriacaoAleatorio(MainScreen.instance.desc:isFemale(), self.smbPed.ficha.corpo)
    smbPedTelaMudou(self, true)
end

function smbPedTelaPele(self, cor, soltou)
    SMB_PED_TELA_ORIGINAL.pele(self, cor, soltou)
    smbPedTelaMudou(self, false)
end

function smbPedTelaCorCabelo(self, cor, soltou)
    SMB_PED_TELA_ORIGINAL.corCabelo(self, cor, soltou)
    smbPedTelaMudou(self, false)
end

function smbPedTelaLerCampo(construcao)
    local prefixo = SMB_PED_CRIACAO.campoPreset .. "="
    for campo in string.gmatch(tostring(construcao or ""), "([^;]+)") do
        if string.sub(campo, 1, #prefixo) == prefixo then return smbPedCriacaoLerPreset(string.sub(campo, #prefixo + 1)) end
    end
    return nil
end

function smbPedTelaTirarCampo(construcao)
    local prefixo = SMB_PED_CRIACAO.campoPreset .. "="
    local campos = {}
    for campo in string.gmatch(tostring(construcao or ""), "([^;]+)") do
        if string.sub(campo, 1, #prefixo) ~= prefixo then campos[#campos + 1] = campo end
    end
    if #campos == 0 then return "" end
    return table.concat(campos, ";") .. ";"
end

function smbPedTelaCarregarPreset(self, caixa)
    local nome = caixa and caixa.options and caixa.options[caixa.selected] or nil
    local construcoes = nome and CharacterCreationMain.readSavedOutfitFile() or nil
    local construcao = construcoes and construcoes[nome] or nil
    SMB_PED_TELA_ORIGINAL.preset(self, caixa)
    if self.smbPed == nil or construcao == nil then return end
    self.smbPed.ficha = smbPedTelaLerCampo(construcao) or smbPedCriacaoPadrao()
    smbPedTelaMudou(self, true)
    smbPedTelaLog("preset|" .. tostring(nome) .. "|" .. smbPedCriacaoResumo(self.smbPed.ficha))
end

function smbPedTelaSalvarPreset(self, botao, joypadData, param2)
    SMB_PED_TELA_ORIGINAL.salvar(self, botao, joypadData, param2)
    if botao.internal == "CANCEL" or self.smbPed == nil then return end
    local nome = botao.parent.entry:getText()
    if nome == "" then return end
    local construcoes = CharacterCreationMain.readSavedOutfitFile()
    local construcao = smbPedTelaTirarCampo(construcoes[nome])
    construcoes[nome] = construcao .. SMB_PED_CRIACAO.campoPreset .. "=" .. smbPedCriacaoCodificarPreset(self.smbPed.ficha) .. ";"
    CharacterCreationMain.writeSaveFile(construcoes)
end

function smbPedTelaNumeroJogador(self)
    if CoopCharacterCreation and CoopCharacterCreation.instance and CoopCharacterCreation.instance.charCreationMain == self then
        return CoopCharacterCreation.instance.playerIndex or 0
    end
    return 0
end

function smbPedTelaCongelar(self, botao)
    if botao == nil or botao.internal ~= "NEXT" or self.smbPed == nil then return end
    smbPedTelaAplicarDesc(self)
    local pedido = smbPedCriacaoCopiar(self.smbPed.ficha)
    local numero = smbPedTelaNumeroJogador(self)
    SMB_PED_TELA_PENDENTE[numero] = pedido
    smbPedTelaLog("jogar|jogador=" .. tostring(numero) .. "|" .. smbPedCriacaoResumo(pedido))
end

function smbPedTelaOpcao(self, botao, x, y)
    smbPedTelaCongelar(self, botao)
    return SMB_PED_TELA_ORIGINAL.opcao(self, botao, x, y)
end

function smbPedTelaOpcaoCoop(self, botao, x, y)
    smbPedTelaCongelar(self, botao)
    return SMB_PED_TELA_ORIGINAL.opcaoCoop(self, botao, x, y)
end

function smbPedTelaVisivel(self, visivel, joypadData)
    local resultado = SMB_PED_TELA_ORIGINAL.visivel(self, visivel, joypadData)
    if visivel and self.smbPed ~= nil then
        smbPedTelaCorpoDaFicha(self)
        smbPedTelaMudou(self, joypadData ~= nil)
    end
    return resultado
end

function smbPedTelaLinhaTem(linha, controle)
    for _, item in ipairs(linha) do
        if item == controle then return true end
    end
    return false
end

function smbPedTelaIndiceLinha(painel, controle)
    for indice, linha in ipairs(painel.joypadButtonsY) do
        if smbPedTelaLinhaTem(linha, controle) then return indice end
    end
    return nil
end

function smbPedTelaInserirLinha(painel, indice, controle)
    if controle == nil or not controle:isVisible() then return indice end
    if controle.isEnabled ~= nil and not controle:isEnabled() then return indice end
    table.insert(painel.joypadButtonsY, indice, {controle})
    if painel.allJoypadButtons ~= nil and not smbPedTelaLinhaTem(painel.allJoypadButtons, controle) then table.insert(painel.allJoypadButtons, controle) end
    return indice + 1
end

function smbPedTelaJoypad(self, joypadData)
    SMB_PED_TELA_ORIGINAL.joypad(self, joypadData)
    local dono = self.parent
    local st = dono and dono.smbPed or nil
    if st == nil or self.joypadButtonsY == nil then return end
    local foco = nil
    if self.joyfocus ~= nil and self.joypadButtonsY[self.joypadIndexY or 1] ~= nil then foco = self:getJoypadFocus() end
    local indiceSexo = smbPedTelaIndiceLinha(self, dono.genderCombo)
    if indiceSexo == nil then return end
    local indice = indiceSexo + 1
    indice = smbPedTelaInserirLinha(self, indice, st.altura)
    indice = smbPedTelaInserirLinha(self, indice, st.busto)
    smbPedTelaInserirLinha(self, indice, st.gluteo)
    local indicePeito = smbPedTelaIndiceLinha(self, dono.chestHairTickBox)
    if indicePeito ~= nil and not dono.chestHairTickBox:isVisible() then table.remove(self.joypadButtonsY, indicePeito) end
    local depois = smbPedTelaIndiceLinha(self, dono.chestHairTickBox) or smbPedTelaIndiceLinha(self, dono.skinColorButton)
    if depois == nil then return end
    indice = depois + 1
    indice = smbPedTelaInserirLinha(self, indice, st.pelos)
    indice = smbPedTelaInserirLinha(self, indice, st.vitiligo)
    indice = smbPedTelaInserirLinha(self, indice, st.olhoCor)
    smbPedTelaInserirLinha(self, indice, st.branco)
    if foco ~= nil and self:setJoypadFocus(foco, self.joyfocus) then return end
    self.joypadIndexY = math.min(self.joypadIndexY or 1, #self.joypadButtonsY)
    self.joypadButtons = self.joypadButtonsY[self.joypadIndexY]
end

function smbPedTelaIdOnline(jogador)
    local leu, id = pcall(jogador.getOnlineID, jogador)
    if not leu or type(id) ~= "number" or id < 0 or id ~= math.floor(id) then return nil end
    if type(getPlayerByOnlineID) == "function" and getPlayerByOnlineID(id) ~= jogador then return nil end
    return id
end

function smbPedTelaBomba()
    local agora = getTimestampMs()
    local restam = 0
    for numero, envio in pairs(SMB_PED_TELA_ENVIOS) do
        restam = restam + 1
        if envio.respondido then
            SMB_PED_TELA_ENVIOS[numero] = nil
        elseif envio.tentativas >= SMB_PED_TELA_TENTATIVAS then
            smbPedTelaLog("pedido_sem_resposta|jogador=" .. tostring(numero) .. "|tentativas=" .. tostring(envio.tentativas))
            SMB_PED_TELA_ENVIOS[numero] = nil
        elseif smbPedTelaIdOnline(envio.jogador) ~= nil then
            local espera = SMB_PED_TELA_REENVIO_MS[math.min(envio.tentativas, #SMB_PED_TELA_REENVIO_MS)] or 0
            if envio.tentativas == 0 or agora - envio.ultimo >= espera then
                envio.tentativas = envio.tentativas + 1
                envio.ultimo = agora
                sendClientCommand(envio.jogador, SMB_PED_CRIACAO.modulo, "ficha", envio.pedido)
                smbPedTelaLog("pedido_enviado|jogador=" .. tostring(numero) .. "|tentativa=" .. tostring(envio.tentativas) .. "|" .. smbPedCriacaoResumo(envio.pedido))
            end
        end
    end
    if restam == 0 then Events.OnTick.Remove(smbPedTelaBomba) end
end

function smbPedTelaEnviar(numero, jogador)
    local pedido = SMB_PED_TELA_PENDENTE[numero]
    if pedido == nil or jogador == nil then return end
    SMB_PED_TELA_PENDENTE[numero] = nil
    SMB_PED_TELA_ENVIADO[numero] = pedido
    if isClient() then
        SMB_PED_TELA_ENVIOS[numero] = {pedido = pedido, jogador = jogador, tentativas = 0, ultimo = 0, respondido = false}
        Events.OnTick.Remove(smbPedTelaBomba)
        Events.OnTick.Add(smbPedTelaBomba)
        return
    end
    if type(smbPedFichaPedido) == "function" then smbPedFichaPedido(jogador, pedido) end
end

function smbPedCriacaoReceber(comando, args)
    if type(args) ~= "table" or SMB_PED_TELA_RESPOSTA[comando] == nil then return end
    SMB_PED_TELA_RESPOSTA[comando][tostring(args.usuario)] = args
    if comando == "ficha" then
        for _, envio in pairs(SMB_PED_TELA_ENVIOS) do
            local leu, usuario = pcall(envio.jogador.getUsername, envio.jogador)
            if leu and tostring(usuario) == tostring(args.usuario) then envio.respondido = true end
        end
    end
    smbPedTelaLog("resposta|" .. tostring(comando) .. "|" .. tostring(args.usuario) .. "|" .. tostring(args.estado) .. "|" .. tostring(args.motivos))
end

function smbPedTelaAoServidor(modulo, comando, args)
    if modulo ~= SMB_PED_CRIACAO.modulo then return end
    smbPedCriacaoReceber(comando, args)
end

function smbPedCriacaoResposta(comando, usuario)
    local tabela = SMB_PED_TELA_RESPOSTA[comando]
    if tabela == nil then return nil end
    return tabela[tostring(usuario)]
end

function smbPedCriacaoEnviado(numero)
    return SMB_PED_TELA_ENVIADO[numero or 0]
end

function smbPedCriacaoPedirAdmin(usuario, campos)
    local jogador = getPlayer()
    if jogador == nil then return false end
    local args = {usuario = usuario, campos = campos}
    if isClient() then
        sendClientCommand(jogador, SMB_PED_CRIACAO.modulo, "admin", args)
        return true
    end
    if type(smbPedFichaAdmin) == "function" then smbPedFichaAdmin(jogador, args) end
    return true
end

function smbPedTelaInstalar()
    CharacterCreationMain.createBodyTypeBtn = smbPedTelaCriarCorpo
    CharacterCreationMain.disableBtn = smbPedTelaDesabilitar
    CharacterCreationMain.onGenderSelected = smbPedTelaSexo
    CharacterCreationMain.onRandomCharacter = smbPedTelaAleatorio
    CharacterCreationMain.loadOutfit = smbPedTelaCarregarPreset
    CharacterCreationMain.saveBuildStep2 = smbPedTelaSalvarPreset
    CharacterCreationMain.onOptionMouseDown = smbPedTelaOpcao
    CoopCharacterCreationMain.onOptionMouseDown = smbPedTelaOpcaoCoop
    CharacterCreationMain.setVisible = smbPedTelaVisivel
    CharacterCreationMain.onSkinColorPicked = smbPedTelaPele
    CharacterCreationMain.onHairColorPicked = smbPedTelaCorCabelo
    CharacterCreationMainCharacterPanel.loadJoypadButtons = smbPedTelaJoypad
    smbPedTelaLog("instalada")
end

smbPedTelaInstalar()
Events.OnCreatePlayer.Add(smbPedTelaEnviar)
Events.OnFETick.Add(smbPedTelaRostoTique)
Events.OnServerCommand.Add(smbPedTelaAoServidor)
