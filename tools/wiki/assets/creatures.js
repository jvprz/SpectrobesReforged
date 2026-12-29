/* Variant previews use only the existing local creature renders. */
'use strict';

/* Idle animations: an <img data-anim> shows its static PNG until it is near the screen, then swaps to the
   looping WebP rendered next to it. Reduced motion, or a missing WebP, keeps the PNG. */
const idleMotion=Boolean(window.matchMedia&&matchMedia('(prefers-reduced-motion: no-preference)').matches);
const idleNear='IntersectionObserver' in window&&new IntersectionObserver(entries=>{
  for(const entry of entries)if(entry.isIntersecting){idleNear.unobserve(entry.target);idleLoad(entry.target);}
},{rootMargin:'300px'});
function idleLoad(img){
  const still=img.dataset.still;if(!still||!/\.png$/.test(still))return;
  const moving=still.replace(/\.png$/,'.webp'),probe=new Image();
  probe.onload=()=>{if(img.dataset.still===still)img.src=moving;};
  probe.src=moving;
}
// now: the visitor picked this image (a color, form or family member), so it is on screen already.
function idleShow(img,url,now){
  img.src=url;img.dataset.still=url;
  if(!idleMotion||!('anim' in img.dataset))return;
  if(idleNear)idleNear.unobserve(img);
  if(now||!idleNear)idleLoad(img);else idleNear.observe(img);
}
for(const img of document.querySelectorAll('img[data-anim]'))idleShow(img,img.getAttribute('src'));

for (const profile of document.querySelectorAll('[data-creature-profile]')) {
  const preview=profile.querySelector('[data-profile-preview]');
  const link=profile.querySelector('[data-preview-link]');
  const caption=profile.querySelector('[data-preview-caption]');
  const buttons=[...profile.querySelectorAll('[data-profile-image]')];
  if(!preview||!link||!caption)continue;
  for(const button of buttons)button.addEventListener('click',()=>{
    idleShow(preview,button.dataset.profileImage,true);
    link.href=button.dataset.profileImage;
    caption.textContent=button.dataset.variantLabel;
    for(const other of buttons)other.setAttribute('aria-pressed',String(other.dataset.profileImage===button.dataset.profileImage));
  });
  const selected=buttons.find(button=>'#'+button.id===location.hash);
  if(selected)selected.click();
}

// Evolution lines: each card combines a color with a custom part; the render for every pair is bundled.
for (const card of document.querySelectorAll('[data-form-card]')) {
  const image=card.querySelector('[data-form-image]');
  const link=card.querySelector('.card-link');
  const profile=link&&link.getAttribute('href');
  const state={color:'0',part:''};
  for (const button of card.querySelectorAll('button[data-color],button[data-part]')) button.addEventListener('click',()=>{
    const field='color' in button.dataset?'color':'part';
    state[field]=button.dataset[field];
    for (const other of button.parentElement.querySelectorAll('button')) other.setAttribute('aria-pressed',String(other===button));
    idleShow(image,card.dataset.base+state.part+state.color+'.png',true);
    if(link)link.href=state.color==='0'?profile:profile+'#variant-'+state.color;
  });
}

// Krawl families: pointing at a variant previews it in the family card.
for (const card of document.querySelectorAll('[data-family-card]')) {
  const image=card.querySelector('[data-family-image]');
  const preview=card.querySelector('[data-family-link]');
  const members=[...card.querySelectorAll('[data-family-member]')];
  const show=member=>{
    idleShow(image,member.dataset.image,true);image.alt=member.dataset.name;preview.href=member.getAttribute('href');
    for (const other of members) other===member?other.setAttribute('aria-current','true'):other.removeAttribute('aria-current');
  };
  for (const member of members){member.addEventListener('pointerenter',()=>show(member));member.addEventListener('focus',()=>show(member));}
  // Krawl with two forms (Swar / Swar Flash): the buttons switch which one the row shows.
  for (const group of card.querySelectorAll('.family-forms')) {
    const link=group.parentElement.querySelector('[data-family-member]');
    for (const button of group.querySelectorAll('button')) button.addEventListener('click',()=>{
      link.href=button.dataset.href;link.dataset.image=button.dataset.image;link.dataset.name=button.dataset.name;
      link.querySelector('img').src=button.dataset.image;link.querySelector('[data-family-name]').textContent=button.dataset.name;
      for (const other of group.querySelectorAll('button')) other.setAttribute('aria-pressed',String(other===button));
      show(link);
    });
  }
}

// A link such as spectrobe-spikan.html#variant-2 opens the profile on that color.
if (/^#variant-\d+$/.test(location.hash)) {
  const button=document.querySelector('[data-form-card] '+location.hash);
  if(button){button.click();addEventListener('load',()=>button.closest('[data-form-card]').scrollIntoView({block:'center'}),{once:true});}
}
