# 💰 Гайд по монетизации и запуску плагина LuminaDrop

Этот документ содержит пошаговую инструкцию, как превратить **LuminaDrop** в источник пассивного и активного дохода через **Modrinth**, **Boosty / Ko-fi / Patreon** и маркетплейсы (**BuiltByBit / Polymart**).

---

## 1. Монетизация на Modrinth (Creator Monetization Program)

Modrinth выплачивает авторам реальные деньги за каждое скачивание их плагинов и модов из пула программы Creator Rewards.

### Пошаговый план:
1. Зарегистрируйтесь на [Modrinth.com](https://modrinth.com/).
2. Перейдите в **Settings** ➔ **Payout Settings** и подключите **PayPal** или **Stripe / Payouts via Venmo**.
3. Нажмите **Create Project** ➔ выберите тип **Plugin**.
4. Заполните поля:
   * **Project Title:** `LuminaDrop — Next-Gen AirDrops & Server Events (Folia & 1.20-1.21)`
   * **Summary:** `Modern, high-performance AirDrop and event plugin utilizing Minecraft 1.19.4+ Display Entities, MiniMessage gradients, and Folia multi-threading.`
   * **Category:** `Management & Utilities` / `World & Generation`
   * **Loaders:** `Paper`, `Purpur`, `Folia`
   * **Versions:** `1.20.4`, `1.20.6`, `1.21`, `1.21.1`, `1.21.2`, `1.21.3`, `1.21.4`
5. В поле **Description** вставьте содержимое файла `README.md`.
6. Во вкладке **Monetization** включите галочку **"Enable Creator Rewards"**.

---

## 2. Настройка платных подписок (Boosty / Ko-fi / Patreon)

Создайте страницу на **Boosty** (для СНГ) и **Ko-fi / Patreon** (для зарубежной аудитории). Рекомендуемая сетка уровней подписки:

| Уровень (Tier) | Стоимость | Что получает подписчик |
| :--- | :--- | :--- |
| **☕ Tier 1: Supporter** | **$3 / 250 ₽ в месяц** | • Роль `Supporter` в Discord<br>• Доступ к закрытому чату авторов<br>• Никнейм в `README.md` в блоке спонсоров |
| **⚡ Tier 2: Early Access** | **$7 / 600 ₽ в месяц** | • Все привилегии Tier 1<br>• Ранний доступ к Dev-билдам с новыми механиками до релиза на Modrinth<br>• Приоритетная поддержка багов |
| **👑 Tier 3: Pro & Custom** | **$19 / 1700 ₽ в месяц** | • Все привилегии Tier 2<br>• Доступ к расширенной **Pro-версии** (с поддержкой ItemsAdder/Oraxen и боссов)<br>• Помощь в индивидуальной настройке лут-таблиц |

---

## 3. Продажа Pro-версии на BuiltByBit и Polymart

Бесплатная версия на Modrinth работает как мощнейшая воронка продаж (Traffic Funnel).

### Сравнение Free (Modrinth) vs Pro (BuiltByBit - $14.99):

```
                        ┌──────────────────────────────────────────────┐
                        │             СХЕМА ВОРОНКИ ПРОДАЖ             │
                        └──────────────────────┬───────────────────────┘
                                               │
                                               ▼
                        ┌──────────────────────────────────────────────┐
                        │        Бесплатный LuminaDrop (Modrinth)       │
                        │ • Display Entities, 4 тира, авто-ивенты      │
                        │ • Выплаты от Modrinth за скачивания          │
                        └──────────────────────┬───────────────────────┘
                                               │ (Ссылка в README & Конфиге)
                                               ▼
                        ┌──────────────────────────────────────────────┐
                        │         LuminaDrop PRO (BuiltByBit / $15)    │
                        │ • Охрана из MythicMobs боссов                │
                        │ • Кастомные 3D текстуры (ItemsAdder/Oraxen)   │
                        │ • Discord Webhook уведомления с эмбедами      │
                        │ • GUI-редактор лута в игре                   │
                        └──────────────────────────────────────────────┘
```

---

## 4. Маркетинг и каналы привлечения клиентов

Чтобы максимизировать скачивания и продажи:
1. **Reddit (`r/admincraft`, `r/mcservers`):** Сделайте пост-шоукейс с заголовком: *"[Free Plugin] We replaced laggy ArmorStand airdrops with 1.20+ Display Entities & Folia multi-threading — Meet LuminaDrop"*.
2. **SpigotMC / Polymart:** Разместите бесплатный ресурс со ссылками на Modrinth и GitHub.
3. **Telegram / VK паблики (СНГ):** Опубликуйте пост в сообществах администраторов Minecraft серверов с демонстрацией готовых тиров лута и MiniMessage градиентов.
